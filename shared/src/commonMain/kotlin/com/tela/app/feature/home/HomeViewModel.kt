package com.tela.app.feature.home

import androidx.lifecycle.ViewModel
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
}

data class HomeState(
    val summary: HomeSummary? = null,
    val sheet: HomeSheet? = null,
    val showAllAlerts: Boolean = false,
    /** Commandes ouvertes, pour lister celles d'un jour de la frise. */
    val orders: List<com.tela.app.data.Order> = emptyList(),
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
) : ViewModel() {
    private data class Ui(val sheet: HomeSheet? = null, val showAllAlerts: Boolean = false)

    private val ui = MutableStateFlow(Ui())

    val state: StateFlow<HomeState> = combine(
        combine(workshops.observeWorkshop(), orders.observeOrders(), groups.observeGroups()) { w, o, g -> Triple(w, o, g) },
        combine(tasks.observeAllTasks(), team.observeMembers(), clients.observeClients()) { t, m, c -> Triple(t, m, c) },
        combine(apprenticeships.observeAll(), salaries.observeAll()) { a, s -> a to s },
        ui,
    ) { (workshop, allOrders, allGroups), (allTasks, members, allClients), (contracts, paid), u ->
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        HomeState(
            summary = HomeSummary.compute(today, workshop?.ownerName.orEmpty(), allOrders, allGroups, allTasks, members, contracts, paid, allClients),
            sheet = u.sheet,
            showAllAlerts = u.showAllAlerts,
            orders = allOrders,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    fun openDay(date: LocalDate) = ui.update { it.copy(sheet = HomeSheet.Day(date)) }

    fun openTasksToday() = ui.update { it.copy(sheet = HomeSheet.TasksToday) }

    fun openDebts() = ui.update { it.copy(sheet = HomeSheet.Debts) }

    fun closeSheet() = ui.update { it.copy(sheet = null) }

    fun toggleAlerts() = ui.update { it.copy(showAllAlerts = !it.showAllAlerts) }
}
