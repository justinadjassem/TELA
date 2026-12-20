package com.tela.app.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.GroupRepository
import com.tela.app.data.repository.OrderRepository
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

data class SearchState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.All,
    val results: SearchResults = SearchResults(emptyList(), emptyList()),
    val today: LocalDate,
) {
    /** Requête normalisée, pour la mise en gras. */
    val highlight: String get() = SearchText.query(query)
    val showClients: Boolean get() = filter != SearchFilter.Orders && results.clients.isNotEmpty()
    val showOrders: Boolean get() = filter != SearchFilter.Clients && results.orders.isNotEmpty()
    val nothingFound: Boolean get() = query.isNotBlank() && !showClients && !showOrders
}

/** 06 Recherche : clients et commandes, par nom, numéro, modèle ou groupe. */
class SearchViewModel(clients: ClientRepository, orders: OrderRepository, groups: GroupRepository) : ViewModel() {
    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    private val input = MutableStateFlow(SearchState(today = today))

    val state: StateFlow<SearchState> = combine(
        input, clients.observeClients(), orders.observeOrders(), groups.observeGroups(),
    ) { current, allClients, allOrders, allGroups ->
        current.copy(results = search(current.query, allClients, allOrders, allGroups))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), input.value)

    fun onQuery(query: String) = input.update { it.copy(query = query) }

    fun onFilter(filter: SearchFilter) = input.update { it.copy(filter = filter) }
}
