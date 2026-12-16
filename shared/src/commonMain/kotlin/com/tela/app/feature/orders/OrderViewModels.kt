package com.tela.app.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.data.BodyZone
import com.tela.app.data.Client
import com.tela.app.data.Format
import com.tela.app.data.Mappers
import com.tela.app.data.store.Collections
import com.tela.app.data.store.Write
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.Order
import com.tela.app.data.OrderGroup
import com.tela.app.data.repository.GroupRepository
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

/** Ligne de la liste : une commande, ou une commande de groupe et ses membres. */
sealed interface OrderItem {
    val deliveryDate: LocalDate?
    val key: String

    data class Single(val order: Order) : OrderItem {
        override val deliveryDate get() = order.deliveryDate
        override val key get() = order.id
    }

    data class Group(val group: OrderGroup, val members: List<Order>) : OrderItem {
        override val deliveryDate get() = group.deliveryDate
        override val key get() = group.id

        /** Le groupe avance au rythme de son membre le moins avancé. */
        val status: OrderStatus get() = members.minByOrNull { it.status.ordinal }?.status ?: OrderStatus.Todo
    }
}

data class OrdersState(
    val today: LocalDate,
    /** null tant que la liste n'est pas chargée. Les commandes livrées n'y figurent pas. */
    val groups: List<Pair<OrderBucket, List<OrderItem>>>? = null,
)

/** Range une commande : aujourd'hui (ou en retard), cette semaine (jusqu'à dimanche), plus tard. */
internal fun bucketOf(date: LocalDate?, today: LocalDate): OrderBucket {
    if (date == null) return OrderBucket.NoDate
    if (date <= today) return OrderBucket.Today
    val sunday = today.plus(DatePeriod(days = DayOfWeek.SUNDAY.ordinal - today.dayOfWeek.ordinal))
    return if (date <= sunday) OrderBucket.ThisWeek else OrderBucket.Later
}

class OrdersViewModel(orders: OrderRepository, groups: GroupRepository) : ViewModel() {
    private val day = today()
    val state: StateFlow<OrdersState> = combine(orders.observeOrders(), groups.observeGroups()) { all, allGroups ->
        val byGroup = all.filter { it.groupId != null }.groupBy { it.groupId }
        val singles = all.filter { it.groupId == null && it.status != OrderStatus.Delivered }.map { OrderItem.Single(it) }
        // Un groupe reste dans la liste tant qu'un de ses membres n'est pas livré (ou qu'il est vide).
        val groupItems = allGroups.map { OrderItem.Group(it, byGroup[it.id].orEmpty()) }
            .filter { g -> g.members.isEmpty() || g.members.any { it.status != OrderStatus.Delivered } }
        val items = (singles + groupItems).sortedWith(compareBy<OrderItem>({ it.deliveryDate == null }, { it.deliveryDate }))
        OrdersState(
            today = day,
            groups = items.groupBy { bucketOf(it.deliveryDate, day) }.toList().sortedBy { it.first.ordinal },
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
    /** « Mesures vérifiées » : le membre passe à « Validé » dans son groupe. */
    val validated: Boolean = false,
    val saved: Boolean = false,
) {
    val invalidIds: Set<String> get() = invalidDrafts(drafts)
}

/**
 * Mesures d'une commande. Une valeur qui diffère de la fiche est marquée « ajustée » pour cette
 * commande seulement ; une mesure que la fiche n'avait pas la rejoint (nouvelle version).
 */
class EditOrderMeasurementsViewModel(
    orderId: String,
    private val orders: OrderRepository,
    private val clients: ClientRepository,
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
                // Commande pas encore mesurée (membre de groupe) : on part des valeurs de la fiche.
                drafts = fields.associate { d ->
                    val value = order.measurements[d.id] ?: client?.measurements?.get(d.id)?.takeIf { order.measurements.isEmpty() }
                    d.id to (value?.let(Format::measurement) ?: "")
                },
                validated = order.measurementsValidated,
            )
        }
    }

    fun onChange(id: String, value: String) = _state.update { it.copy(drafts = it.drafts + (id to cleanMeasureInput(value))) }

    fun toggleZone(zone: BodyZone) = _state.update {
        it.copy(collapsed = if (zone in it.collapsed) it.collapsed - zone else it.collapsed + zone)
    }

    fun toggleValidated() = _state.update { it.copy(validated = !it.validated) }

    fun save() {
        val s = _state.value
        val order = s.order ?: return
        if (s.invalidIds.isNotEmpty()) return
        val values = s.drafts.mapNotNull { (id, v) -> Format.parseMeasurement(v)?.let { id to it } }.toMap()
        val card = s.client?.measurements.orEmpty()
        val adjusted = values.filter { (id, v) -> card[id]?.let { it != v } == true }.keys
        val updated = order.copy(measurements = values, adjustedMeasurementIds = adjusted, measurementsValidated = s.validated)
        val newOnes = values.filterKeys { it !in card }
        val client = s.client
        if (client != null && newOnes.isNotEmpty()) {
            clients.recordMeasurements(
                client, newOnes, today(), orderId = order.id,
                extraWrites = listOf(Write.Set(Collections.ORDERS, order.id, Mappers.orderToMap(updated))),
            )
        } else {
            orders.saveOrder(updated)
        }
        _state.update { it.copy(saved = true) }
    }
}
