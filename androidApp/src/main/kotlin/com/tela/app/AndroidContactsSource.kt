package com.tela.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.tela.app.auth.PhoneRules
import com.tela.app.contacts.ContactsSource
import com.tela.app.contacts.PhoneContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/** Lecture du carnet de contacts Android, avec demande d'autorisation au premier usage. */
class AndroidContactsSource(
    private val context: Context,
    private val currentActivity: () -> Activity?,
) : ContactsSource {
    override val available: Boolean = true

    private val requestCount = AtomicInteger()

    private fun granted() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    override suspend fun requestAccess(): Boolean {
        if (granted()) return true
        val activity = currentActivity() as? ComponentActivity ?: return false
        return suspendCancellableCoroutine { continuation ->
            var launcher: ActivityResultLauncher<String>? = null
            launcher = activity.activityResultRegistry.register(
                "tela_contacts_${requestCount.incrementAndGet()}",
                ActivityResultContracts.RequestPermission(),
            ) { ok ->
                launcher?.unregister()
                if (continuation.isActive) continuation.resume(ok)
            }
            continuation.invokeOnCancellation { launcher.unregister() }
            launcher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    override suspend fun loadContacts(): List<PhoneContact> = withContext(Dispatchers.IO) {
        if (!granted()) return@withContext emptyList()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        val seen = HashSet<Pair<String, String>>()
        val contacts = ArrayList<PhoneContact>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, null, null, null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)?.trim().orEmpty()
                val raw = cursor.getString(1)?.trim().orEmpty()
                if (name.isEmpty() || raw.isEmpty()) continue
                // Numéros togolais ramenés au format +228… ; les autres gardés tels quels.
                val number = PhoneRules.normalize(raw) ?: raw.filter { it.isDigit() || it == '+' }
                // Un même numéro enregistré deux fois (formats différents) n'apparaît qu'une fois.
                if (seen.add(name to number)) contacts += PhoneContact(name, number)
            }
        }
        val collator = Collator.getInstance(Locale.FRENCH).apply { strength = Collator.PRIMARY }
        contacts.sortedWith { a, b -> collator.compare(a.name, b.name) }
    }
}
