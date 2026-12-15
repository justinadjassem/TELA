package com.tela.app.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.data.BodyZone
import com.tela.app.data.Client
import com.tela.app.data.Format
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.Order
import com.tela.app.data.OrderStatus
import com.tela.app.data.Template
import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.OrderRepository
import com.tela.app.feature.measures.cleanMeasureInput
import com.tela.app.feature.measures.invalidDrafts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

// ---------------------------------------------------------------- 04 Commandes

/** Groupes de la liste, selon la date de livraison. */
enum class OrderBucket { Today, ThisWeek, Later, NoDate }

data class OrdersState(
    val today: LocalDate,
    /** null tant que la liste n'est pas chargée. Les commandes livrées n'y figurent pas. */
    val groups: List<Pair<OrderBucket, List<Order>>>? = null,
)

/** Range une commande : aujourd'hui (ou en retard), cette semaine (jusqu'à dimanche), plus tard. */
internal fun bucketOf(date: LocalDate?, today: LocalDate): OrderBucket {
    if (date == null) return OrderBucket.NoDate
    if (date <= today) return OrderBucket.Today
    val sunday = today.plus(DatePeriod(days = DayOfWeek.SUNDAY.ordinal - today.dayOfWeek.ordinal))
    return if (date <= sunday) OrderBucket.ThisWeek else OrderBucket.Later
}

class OrdersViewModel(orders: OrderRepository) : ViewModel() {
    private val day = today()
    val state: StateFlow<OrdersState> = orders.observeOrders().map { all ->
        val open = all.filter { it.status != OrderStatus.Delivered }
        OrdersState(
            today = day,
            groups = open.groupBy { bucketOf(it.deliveryDate, day) }.toList().sortedBy { it.first.ordinal },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrdersState(day))
}

// ---------------------------------------------------------------- 05 Détail commande

data class OrderDetailState(
    val today: LocalDate,
    val order: Order? = null,
    val client: Client? = null,
    val template: Template? = null,
    val catalog: List<MeasurementDefinition> = emptyList(),
    val measurementsCollapsed: Boolean = false,
) {
    /** Mesures de la commande, dans l'ordre du gabarit puis du catalogue. */
    val measurementFields: List<MeasurementDefinition>
        get() {
            val values = order?.measurements.orEmpty()
            val byId = catalog.associateBy { it.id }
            val fromTemplate = template?.measurementIds?.mapNotNull(byId::get).orEmpty()
            val others = catalog.filter { it.id in values && it !in fromTemplate }
            return fromTemplate + others
        }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class OrderDetailViewModel(
    orderId: String,
    private val orders: OrderRepository,
    clients: ClientRepository,
    catalog: CatalogRepository,
) : ViewModel() {
    private val collapsed = MutableStateFlow(false)

    val state: StateFlow<OrderDetailState> = combine(
        orders.observeOrder(orderId),
        orders.observeOrder(orderId).flatMapLatest { o -> if (o == null) flowOf(null) else clients.observeClient(o.clientId) },
        catalog.observeTemplates(),
        catalog.observeMeasurements(),
        collapsed,
    ) { order, client, templates, defs, isCollapsed ->
        OrderDetailState(
            today = today(),
            order = order,
            client = client,
            template = templates.firstOrNull { it.id == order?.templateId },
            catalog = defs,
            measurementsCollapsed = isCollapsed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderDetailState(today()))

    fun toggleMeasurements() = collapsed.update { !it }

    /** Passe la commande à l'étape suivante (« Passer à « Prêt » »). */
    fun advance() {
        val order = state.value.order ?: return
        order.status.next?.let { orders.saveOrder(order.copy(status = it)) }
    }

    /** Toucher une étape de la barre corrige le statut (retour en arrière compris). */
    fun setStatus(status: OrderStatus) {
        val order = state.value.order ?: return
        if (order.status != status) orders.saveOrder(order.copy(status = status))
    }
}

// ---------------------------------------------------------------- Mesures d'une commande

data class EditOrderMeasurementsState(
    val order: Order? = null,
    val client: Client? = null,
    val fields: List<MeasurementDefinition> = emptyList(),
    val drafts: Map<String, String> = emptyMap(),
    val collapsed: Set<BodyZone> = emptySet(),
    val saved: Boolean = false,
) {
    val invalidIds: Set<String> get() = invalidDrafts(drafts)
}

/**
 * Modifie les mesures d'une commande seulement : la fiche client n'est pas touchée. Une valeur
 * qui diffère de la fiche est marquée « ajustée » pour cette commande.
 */
class EditOrderMeasurementsViewModel(
    orderId: String,
    private val orders: OrderRepository,
    clients: ClientRepository,
    catalog: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(EditOrderMeasurementsState())
    val state: StateFlow<EditOrderMeasurementsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val order = orders.observeOrder(orderId).filterNotNull().first()
            val client = clients.observeClient(order.clientId).first()
            val defs = catalog.observeMeasurements().first { it.isNotEmpty() }
            val template = catalog.observeTemplates().first().firstOrNull { it.id == order.templateId }
            val byId = defs.associateBy { it.id }
            val fromTemplate = template?.measurementIds?.mapNotNull(byId::get).orEmpty()
            val fields = fromTemplate + defs.filter { it.id in order.measurements && it !in fromTemplate }
            _state.value = EditOrderMeasurementsState(
                order = order,
                client = client,
                fields = fields,
                drafts = fields.associate { d -> d.id to (order.measurements[d.id]?.let(Format::measurement) ?: "") },
            )
        }
    }

    fun onChange(id: String, value: String) = _state.update { it.copy(drafts = it.drafts + (id to cleanMeasureInput(value))) }

    fun toggleZone(zone: BodyZone) = _state.update {
        it.copy(collapsed = if (zone in it.collapsed) it.collapsed - zone else it.collapsed + zone)
    }

    fun save() {
        val s = _state.value
        val order = s.order ?: return
        if (s.invalidIds.isNotEmpty()) return
        val values = s.drafts.mapNotNull { (id, v) -> Format.parseMeasurement(v)?.let { id to it } }.toMap()
        val card = s.client?.measurements.orEmpty()
        val adjusted = values.filter { (id, v) -> card[id]?.let { it != v } == true }.keys
        orders.saveOrder(order.copy(measurements = values, adjustedMeasurementIds = adjusted))
        _state.update { it.copy(saved = true) }
    }
}
