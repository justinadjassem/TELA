package com.tela.app

import com.tela.app.auth.AuthRepository
import com.tela.app.auth.FakeAuthRepository
import com.tela.app.contacts.ContactsSource
import com.tela.app.contacts.NoContactsSource
import com.tela.app.photos.NoPhotoStore
import com.tela.app.photos.PhotoStore
import com.tela.app.reminders.NoReminderNotifier
import com.tela.app.reminders.ReminderNotifier
import com.tela.app.data.store.DocumentStore
import com.tela.app.data.store.InMemoryDocumentStore
import com.tela.app.di.initKoin
import org.koin.dsl.module

/**
 * Appelé depuis iOSApp.swift.
 * TODO (étape 11) : remplacer la connexion simulée et le stockage en mémoire par Firebase.
 */
fun startKoinIos() {
    initKoin(
        module {
            single<AuthRepository> { FakeAuthRepository() }
            single<DocumentStore> { InMemoryDocumentStore() }
            single<ContactsSource> { NoContactsSource() }
            single<PhotoStore> { NoPhotoStore() }
            single<ReminderNotifier> { NoReminderNotifier() }
        }
    )
}
