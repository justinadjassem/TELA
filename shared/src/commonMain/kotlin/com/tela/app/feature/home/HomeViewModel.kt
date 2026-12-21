package com.tela.app.feature.home

import androidx.lifecycle.ViewModel
import com.tela.app.data.Preferences
import com.tela.app.data.Session
import androidx.lifecycle.viewModelScope
import com.tela.app.data.repository.ApprenticeshipRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.GroupRepository
import com.tela.app.data.repository.OrderRepository
import com.tela.app.data.repository.SalaryRepository
import com.tela.app.data.repository.TaskRepository
import com.tela.app.data.repository.TeamRepository
import com.tela.app.data.repository.WorkshopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Feuille ouverte sur l'accueil : un jour de la frise, ou les tâches dues aujourd'hui. */
sealed interface HomeSheet {
    data class Day(val date: LocalDate) : HomeSheet
    data object TasksToday : HomeSheet
    /** Détail du reste à encaisser : qui doit quoi. */
    data object Debts : HomeSheet
    /** La cloche : les rappels (À traiter), marqués comme lus à l'ouverture. */
    data object Notifications : HomeSheet
}

/** « Bien démarrer » : 4 étapes, la première (créer l'atelier) est faite à la connexion. */
data class Onboarding(val hasClient: Boolean, val hasOrder: Boolean, val templatesChecked: Boolean) {
    val doneCount: Int get() = 1 + listOf(hasClient, hasOrder, templatesChecked).count { it }
    val complete: Boolean get() = doneCount == 4
}

/** Clé stable d'un rappel, pour savoir s'il a déjà été vu (point rouge de la cloche). */
val HomeAlert.key: String
    get() = when (this) {
        is HomeAlert.LateOrder -> "late-${order.id}-${order.deliveryDate}"
        is HomeAlert.UnpaidDelivered -> "unpaid-${order.id}"
        is HomeAlert.LateTask -> "task-${task.id}-${task.dueDate}"
        is HomeAlert.Team -> reminder.key
    }

data class HomeState(
    val summary: HomeSummary? = null,
    val sheet: HomeSheet? = null,
    val showAllAlerts: Boolean = false,
    /** Commandes ouvertes, pour lister celles d'un jour de la frise. */
    val orders: List<com.tela.app.data.Order> = emptyList(),
    /** Carte « Bien démarrer » (patron seulement), null une fois les 4 étapes faites. */
    val onboarding: Onboarding? = null,
    /** Un rappel n'a pas encore été vu : point rouge sur la cloche. */
    val unreadAlerts: Boolean = false,
    /** Nom de l'atelier (signature des messages « Relancer » et « Prévenir »). */
    val workshopName: String = "",
    /** Gabarits prêts (étape « Vérifier vos gabarits »). */
    val templateCount: Int = 0,
)

class HomeViewModel(
    workshops: WorkshopRepository,
    orders: OrderRepository,
    groups: GroupRepository,
    tasks: TaskRepository,
    team: TeamRepository,
    apprenticeships: ApprenticeshipRepository,
    salaries: SalaryRepository,
    clients: ClientRepository,
    private val prefs: Preferences,
    catalog: com.tela.app.data.repository.CatalogRepository,
) : ViewModel() {
    private data class Ui(val sheet: HomeSheet? = null, val showAllAlerts: Boolean = false)

    private val ui = MutableStateFlow(Ui())

    val state: StateFlow<HomeState> = combine(
        combine(workshops.observeWorkshop(), orders.observeOrders(), groups.observeGroups()) { w, o, g -> Triple(w, o, g) },
        combine(tasks.observeAllTasks(), team.observeMembers(), clients.observeClients()) { t, m, c -> Triple(t, m, c) },
        combine(apprenticeships.observeAll(), salaries.observeAll(), prefs.version, catalog.observeTemplates()) { a, s, _, t -> Triple(a, s, t.size) },
        ui,
    ) { (workshop, allOrders, allGroups), (allTasks, members, allClients), (contracts, paid, templateCount), u ->
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val summary = HomeSummary.compute(today, workshop?.ownerName.orEmpty(), allOrders, allGroups, allTasks, members, contracts, paid, allClients)
        val seen = prefs.getStrings(Preferences.SEEN_ALERTS)
        val onboarding = Onboarding(allClients.isNotEmpty(), allOrders.isNotEmpty(), prefs.getBoolean(Preferences.TEMPLATES_CHECKED))
        HomeState(
            summary = summary,
            sheet = u.sheet,
            showAllAlerts = u.showAllAlerts,
            orders = allOrders,
            onboarding = onboarding.takeIf { Session.isOwner && !it.complete },
            unreadAlerts = summary.alerts.any { it.key !in seen },
            workshopName = workshop?.ownerName.orEmpty(),
            templateCount = templateCount,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    fun openDay(date: LocalDate) = ui.update { it.copy(sheet = HomeSheet.Day(date)) }

    fun openTasksToday() = ui.update { it.copy(sheet = HomeSheet.TasksToday) }

    fun openDebts() = ui.update { it.copy(sheet = HomeSheet.Debts) }

    fun closeSheet() = ui.update { it.copy(sheet = null) }

    /** Ouvre la cloche : les rappels affichés sont désormais vus. */
    fun openNotifications() {
        val alerts = state.value.summary?.alerts.orEmpty()
        prefs.putStrings(Preferences.SEEN_ALERTS, alerts.map { it.key }.toSet())
        ui.update { it.copy(sheet = HomeSheet.Notifications) }
    }

    fun toggleAlerts() = ui.update { it.copy(showAllAlerts = !it.showAllAlerts) }
}
