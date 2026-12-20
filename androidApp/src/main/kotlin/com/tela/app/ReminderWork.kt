package com.tela.app

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.tela.app.data.repository.ApprenticeshipRepository
import com.tela.app.data.repository.SalaryRepository
import com.tela.app.data.repository.TeamRepository
import com.tela.app.reminders.ReminderNotifier
import com.tela.app.reminders.Reminders
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.time.Clock

private const val CHANNEL_ID = "team_reminders"
private const val TAG = "TelaRappels"

/**
 * Vérification quotidienne des rappels de l'équipe, même app fermée. Chaque rappel n'est
 * notifié qu'une fois (clés déjà envoyées gardées dans les préférences de l'app).
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val team: TeamRepository by inject()
    private val apprenticeships: ApprenticeshipRepository by inject()
    private val salaries: SalaryRepository by inject()

    override suspend fun doWork(): Result {
        if (FirebaseAuth.getInstance().currentUser == null) return Result.success()
        val data = withTimeoutOrNull(30_000) {
            Triple(team.observeMembers().first(), apprenticeships.observeAll().first(), salaries.observeAll().first())
        } ?: return Result.retry()
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val reminders = Reminders.compute(today, data.first, data.second, data.third)
        val prefs = applicationContext.getSharedPreferences("tela_rappels", Context.MODE_PRIVATE)
        val sent = prefs.getStringSet("sent", emptySet()).orEmpty()
        val fresh = reminders.filter { it.key !in sent }
        if (fresh.isEmpty()) return Result.success()
        if (!canNotify(applicationContext)) {
            Log.i(TAG, "${fresh.size} rappel(s) sans autorisation de notifier")
            return Result.success()
        }
        createChannel(applicationContext)
        val open = PendingIntent.getActivity(
            applicationContext, 0,
            Intent(applicationContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        fresh.forEach { r ->
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(r.title)
                .setContentText(r.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(r.text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(applicationContext).notify(r.key.hashCode(), notification)
            } catch (e: SecurityException) {
                Log.w(TAG, "Notification refusée", e)
            }
        }
        prefs.edit().putStringSet("sent", sent + fresh.map { it.key }).apply()
        return Result.success()
    }

    companion object {
        /** Planifie la vérification une fois par jour, vers 8 h, et une tout de suite. */
        fun schedule(context: Context) {
            val now = LocalDateTime.now()
            var next = now.withHour(8).withMinute(0).withSecond(0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
                .build()
            val work = WorkManager.getInstance(context)
            work.enqueueUniquePeriodicWork("tela_rappels", ExistingPeriodicWorkPolicy.KEEP, request)
            // Aussi à l'ouverture de l'app : un rappel du jour n'attend pas le lendemain 8 h.
            work.enqueueUniqueWork("tela_rappels_ouverture", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<ReminderWorker>().build())
        }

        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val channel = NotificationChannel(CHANNEL_ID, "Rappels de l'équipe", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Frais d'apprentissage, examens, fins de contrat et salaires"
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        fun canNotify(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
}

/** Demande l'autorisation de notifier (Android 13 et plus) au moment où elle sert. */
class AndroidReminderNotifier(
    private val context: Context,
    private val currentActivity: () -> Activity?,
) : ReminderNotifier {
    private val requestCount = AtomicInteger()

    override suspend fun requestPermission(): Boolean {
        if (ReminderWorker.canNotify(context)) return true
        val activity = currentActivity() as? ComponentActivity ?: return false
        return suspendCancellableCoroutine { continuation ->
            var launcher: ActivityResultLauncher<String>? = null
            launcher = activity.activityResultRegistry.register(
                "tela_notif_${requestCount.incrementAndGet()}",
                ActivityResultContracts.RequestPermission(),
            ) { ok ->
                launcher?.unregister()
                if (continuation.isActive) continuation.resume(ok)
            }
            continuation.invokeOnCancellation { launcher.unregister() }
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
