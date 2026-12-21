package com.tela.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.tela.app.auth.AuthRepository
import com.tela.app.contacts.ContactsSource
import com.tela.app.photos.PhotoStore
import com.tela.app.reminders.ReminderNotifier
import com.tela.app.data.store.DocumentStore
import com.tela.app.data.remote.RemoteDocumentStore
import com.tela.app.di.initKoin
import org.koin.dsl.module
import java.lang.ref.WeakReference

class TelaApplication : Application() {
    private var resumedActivity = WeakReference<Activity>(null)

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                resumedActivity = WeakReference(activity)
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        initKoin(
            module {
                single<AuthRepository> { FirebaseAuthRepository(this@TelaApplication) { resumedActivity.get() } }
                single<DocumentStore> { RemoteDocumentStore(AndroidFirestoreBackend()) }
                single<ContactsSource> { AndroidContactsSource(this@TelaApplication) { resumedActivity.get() } }
                single<PhotoStore> { AndroidPhotoStore(this@TelaApplication) { resumedActivity.get() } }
                single<com.tela.app.data.Preferences> { AndroidPreferences(this@TelaApplication) }
                single<ReminderNotifier> { AndroidReminderNotifier(this@TelaApplication) { resumedActivity.get() } }
            }
        )
        // Rappels de l'équipe : vérification quotidienne, même app fermée.
        ReminderWorker.schedule(this)
    }
}
