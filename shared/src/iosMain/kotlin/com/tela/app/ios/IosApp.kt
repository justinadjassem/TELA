package com.tela.app.ios

import com.tela.app.contacts.ContactsSource
import com.tela.app.contacts.NoContactsSource
import com.tela.app.data.Access
import com.tela.app.data.Format
import com.tela.app.data.MeasureUnit
import com.tela.app.data.Session
import com.tela.app.data.remote.FirestoreBackend
import com.tela.app.data.remote.RemoteDocumentStore
import com.tela.app.data.repository.FinanceMigration
import com.tela.app.data.repository.WorkshopRepository
import com.tela.app.data.store.DocumentStore
import com.tela.app.auth.AuthRepository
import com.tela.app.di.initKoin
import com.tela.app.feature.clients.ClientDetailViewModel
import com.tela.app.feature.clients.ClientsViewModel
import com.tela.app.feature.group.GroupViewModel
import com.tela.app.feature.home.HomeViewModel
import com.tela.app.feature.orders.OrderDetailViewModel
import com.tela.app.feature.orders.OrdersViewModel
import com.tela.app.feature.search.SearchViewModel
import com.tela.app.feature.settings.ProfileViewModel
import com.tela.app.feature.settings.SettingsViewModel
import com.tela.app.feature.signin.SignInViewModel
import com.tela.app.feature.templates.TemplatesViewModel
import com.tela.app.photos.NoPhotoStore
import com.tela.app.photos.PhotoStore
import com.tela.app.reminders.NoReminderNotifier
import com.tela.app.reminders.ReminderNotifier
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

/**
 * Point d'entrée de l'app iPhone (interface SwiftUI). Swift fournit les adaptateurs Firebase ;
 * tout le reste (données, droits, calculs) est le code partagé avec Android.
 */
object IosApp {
    private val scope = MainScope()

    fun start(firestore: FirestoreBackend, auth: PhoneAuthBackend, photos: PhotoBackend) {
        initKoin(
            module {
                single<AuthRepository> { IosAuthRepository(auth) }
                single<DocumentStore> { RemoteDocumentStore(firestore) }
                single<ContactsSource> { NoContactsSource() }
                single<PhotoStore> { IosPhotoStore(photos) }
                single<ReminderNotifier> { NoReminderNotifier() }
                single<com.tela.app.data.Preferences> { IosPreferences() }
            }
        )
        val koin = KoinPlatform.getKoin()
        val store: DocumentStore = koin.get()
        val workshops: WorkshopRepository = koin.get()
        val migration: FinanceMigration = koin.get()
        // Mêmes réglages de session que l'app Android (App.kt) : accès, unité, montants déplacés.
        scope.launch {
            store.access.collect { access ->
                Session.access = access
                if (access is Access.Owner) runCatching { migration.run() }
            }
        }
        scope.launch {
            workshops.observeWorkshop().collect { Format.unit = it?.unit ?: MeasureUnit.Centimeter }
        }
    }

    /** Accès de la personne connectée, suivi depuis Swift (onglets, droits). */
    fun accessFlow(): kotlinx.coroutines.flow.Flow<Access> = KoinPlatform.getKoin().get<DocumentStore>().access

    // ViewModels des écrans SwiftUI

    private inline fun <reified VM : androidx.lifecycle.ViewModel> box(vararg params: Any?): ViewModelBox<VM> =
        ViewModelBox(KoinPlatform.getKoin().get<VM> { parametersOf(*params) })

    fun signIn(): ViewModelBox<SignInViewModel> = box()
    fun home(): ViewModelBox<HomeViewModel> = box()

    /** Agenda ouvert sur un jour (« 2026-12-23 ») ou sur aujourd'hui. */
    fun agenda(date: String?): ViewModelBox<com.tela.app.feature.home.AgendaViewModel> =
        box(date?.let(kotlinx.datetime.LocalDate::parse))
    fun orders(): ViewModelBox<OrdersViewModel> = box()
    fun orderDetail(orderId: String): ViewModelBox<OrderDetailViewModel> = box(orderId)
    fun group(groupId: String): ViewModelBox<GroupViewModel> = box(groupId)
    fun clients(): ViewModelBox<ClientsViewModel> = box()
    fun clientDetail(clientId: String): ViewModelBox<ClientDetailViewModel> = box(clientId)
    fun search(): ViewModelBox<SearchViewModel> = box()
    fun templates(): ViewModelBox<TemplatesViewModel> = box()
    fun settings(): ViewModelBox<SettingsViewModel> = box()

    // Étape 11b : création (client, commande, groupe), mesures, paiement

    fun newClient(): ViewModelBox<com.tela.app.feature.clients.NewClientViewModel> = box()
    fun newOrder(clientId: String?): ViewModelBox<com.tela.app.feature.order.NewOrderViewModel> = box(clientId)
    fun editMeasurements(clientId: String, templateId: String?): ViewModelBox<com.tela.app.feature.clients.EditMeasurementsViewModel> = box(clientId, templateId)
    fun editOrderMeasurements(orderId: String): ViewModelBox<com.tela.app.feature.orders.EditOrderMeasurementsViewModel> = box(orderId)
    fun newGroup(): ViewModelBox<com.tela.app.feature.group.NewGroupViewModel> = box()
    // Étape 11c : équipe, apprentissage, rôles, gabarits

    fun team(): ViewModelBox<com.tela.app.feature.team.TeamViewModel> = box()
    fun member(memberId: String): ViewModelBox<com.tela.app.feature.team.MemberViewModel> = box(memberId)
    fun roles(): ViewModelBox<com.tela.app.feature.team.RolesViewModel> = box()
    fun contract(memberId: String): ViewModelBox<com.tela.app.feature.team.ContractViewModel> = box(memberId)
    fun templateEditor(templateId: String?): ViewModelBox<com.tela.app.feature.templates.TemplateEditorViewModel> = box(templateId)

    fun groupPayment(groupId: String): ViewModelBox<com.tela.app.feature.group.GroupPaymentViewModel> = box(groupId)

    /** Dates et heures construites depuis Swift (sélecteurs natifs). */
    fun date(year: Int, month: Int, day: Int): kotlinx.datetime.LocalDate = kotlinx.datetime.LocalDate(year, month, day)
    fun time(hour: Int, minute: Int): kotlinx.datetime.LocalTime = kotlinx.datetime.LocalTime(hour, minute)
    fun monthNumber(date: kotlinx.datetime.LocalDate): Int = date.month.ordinal + 1
    fun profile(): ViewModelBox<ProfileViewModel> = box()
}
