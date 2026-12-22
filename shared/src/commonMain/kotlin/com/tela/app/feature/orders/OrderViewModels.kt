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
import com.tela.app.data.Payment
import com.tela.app.data.OrderGroup
import com.tela.app.data.repository.GroupRepository
import com.tela.app.data.OrderStatus
import com.tela.app.data.Task
import com.tela.app.data.TaskStatus
import com.tela.app.data.TeamMember
import com.tela.app.data.Template
import com.tela.app.data.repository.Ids
import com.tela.app.data.repository.OrderWrites
import com.tela.app.data.repository.TaskRepository
import com.tela.app.data.repository.TeamRepository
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
import kotlinx.datetime.LocalTime
import com.tela.app.data.Fitting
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
    // Tâches (étape 8b)
    val tasks: List<Task> = emptyList(),
    val team: List<TeamMember> = emptyList(),
    val tasksCollapsed: Boolean = false,
    val showArchived: Boolean = false,
    val taskSheet: TaskDraft? = null,
    /** Feuille « Encaisser » ouverte. */
    val collect: CollectDraft? = null,
    /** Feuille d'un rendez-vous (livraison ou essayage) ouverte. */
    val schedule: ScheduleDraft? = null,
) {
    val visibleTasks: List<Task> get() = tasks.filter { it.archived == showArchived }
    val archivedCount: Int get() = tasks.count { it.archived }
    fun member(id: String?): TeamMember? = team.firstOrNull { it.id == id }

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

enum class ScheduleKind { Delivery, Fitting }

/** Rendez-vous en cours de modification : livraison, ou essayage n° [index] (null : nouveau). */
data class ScheduleDraft(val kind: ScheduleKind, val date: LocalDate, val time: LocalTime?, val index: Int? = null)

/** Fiche « Tâche » : nouvelle tâche ([id] null) ou modification. */
data class TaskDraft(
    val id: String? = null,
    val title: String = "",
    val assigneeId: String? = null,
    val dueDate: LocalDate? = null,
    /** Heure limite, facultative (« Avant 18:00 »). */
    val dueTime: LocalTime? = null,
    val note: String = "",
    val status: TaskStatus = TaskStatus.Todo,
    val cancelReason: String = "",
    val archived: Boolean = false,
    val pickingDate: Boolean = false,
    val includeMeasurements: Boolean = true,
) {
    val canSave: Boolean get() = title.isNotBlank()
}

/** Types de tâche proposés ; le tailleur peut aussi saisir le sien. */
val TaskTypes = listOf("Coupe", "Couture", "Broderie", "Finitions", "Repassage")

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class OrderDetailViewModel(
    orderId: String,
    private val orders: OrderRepository,
    clients: ClientRepository,
    catalog: CatalogRepository,
    private val tasks: TaskRepository,
    team: TeamRepository,
) : ViewModel() {
    private data class Ui(
        val measurementsCollapsed: Boolean = false,
        val tasksCollapsed: Boolean = false,
        val showArchived: Boolean = false,
        val sheet: TaskDraft? = null,
        val collect: CollectDraft? = null,
        val schedule: ScheduleDraft? = null,
    )

    private val ui = MutableStateFlow(Ui())

    val state: StateFlow<OrderDetailState> = combine(
        combine(
            orders.observeOrder(orderId),
            orders.observeOrder(orderId).flatMapLatest { o -> if (o == null) flowOf(null) else clients.observeClient(o.clientId) },
        ) { o, c -> o to c },
        combine(catalog.observeTemplates(), catalog.observeMeasurements()) { t, m -> t to m },
        tasks.observeTasksForOrder(orderId),
        team.observeMembers(),
        ui,
    ) { (order, client), (templates, defs), orderTasks, members, u ->
        OrderDetailState(
            today = today(),
            order = order,
            client = client,
            template = templates.firstOrNull { it.id == order?.templateId },
            catalog = defs,
            measurementsCollapsed = u.measurementsCollapsed,
            tasks = orderTasks,
            team = members,
            tasksCollapsed = u.tasksCollapsed,
            showArchived = u.showArchived,
            taskSheet = u.sheet,
            collect = u.collect,
            schedule = u.schedule,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrderDetailState(today()))

    // Rendez-vous : livraison et essayages (date et heure facultative)

    fun editDelivery() {
        val order = state.value.order ?: return
        ui.update { it.copy(schedule = ScheduleDraft(ScheduleKind.Delivery, order.deliveryDate ?: today(), order.deliveryTime)) }
    }

    /** [index] : l'essayage à modifier, ou null pour en ajouter un (une semaine après le dernier). */
    fun editFitting(index: Int?) {
        val order = state.value.order ?: return
        val existing = index?.let { order.fittings.getOrNull(it) }
        val date = existing?.date ?: (order.fittings.lastOrNull()?.date?.plus(DatePeriod(days = 7)) ?: today()).let { if (it < today()) today() else it }
        ui.update { it.copy(schedule = ScheduleDraft(ScheduleKind.Fitting, date, existing?.time, index)) }
    }

    fun updateSchedule(draft: ScheduleDraft) = ui.update { it.copy(schedule = draft) }

    fun closeSchedule() = ui.update { it.copy(schedule = null) }

    fun saveSchedule() {
        val draft = ui.value.schedule ?: return
        val order = state.value.order ?: return
        val updated = when (draft.kind) {
            ScheduleKind.Delivery -> order.copy(deliveryDate = draft.date, deliveryTime = draft.time)
            ScheduleKind.Fitting -> {
                val fitting = Fitting(draft.date, draft.time)
                val list = if (draft.index == null) order.fittings + fitting
                else order.fittings.mapIndexed { i, f -> if (i == draft.index) fitting else f }
                order.copy(fittings = list.sortedBy { it.date })
            }
        }
        orders.saveOrder(updated)
        closeSchedule()
    }

    /** Retire l'essayage ouvert (essayage annulé ou ajouté par erreur). */
    fun removeFitting() {
        val draft = ui.value.schedule ?: return
        val order = state.value.order ?: return
        val index = draft.index ?: return closeSchedule()
        orders.saveOrder(order.copy(fittings = order.fittings.filterIndexed { i, _ -> i != index }))
        closeSchedule()
    }

    fun toggleMeasurements() = ui.update { it.copy(measurementsCollapsed = !it.measurementsCollapsed) }

    /**
     * Passe la commande à l'étape suivante (« Passer à « Prêt » »). Pour « Livré » avec un reste
     * à payer, on propose d'abord d'encaisser (on peut aussi livrer sans encaisser).
     */
    fun advance() {
        val order = state.value.order ?: return
        val next = order.status.next ?: return
        if (next == OrderStatus.Delivered && order.remainingToPay > 0) {
            ui.update { it.copy(collect = CollectDraft.of(order.remainingToPay, deliverAfter = true)) }
            return
        }
        setStatus(next)
    }

    // Encaissement

    fun openCollect() {
        val order = state.value.order ?: return
        if (order.remainingToPay > 0) ui.update { it.copy(collect = CollectDraft.of(order.remainingToPay)) }
    }

    fun updateCollect(draft: CollectDraft) = ui.update { it.copy(collect = draft) }

    fun closeCollect() = ui.update { it.copy(collect = null) }

    /** Enregistre le versement ; s'il était demandé en livrant, la commande passe à « Livré » dans la même écriture. */
    fun saveCollect() {
        val draft = ui.value.collect ?: return
        val order = state.value.order ?: return
        if (!draft.valid) return
        val paid = order.copy(payments = order.payments + Payment(Ids.newId(), draft.amount, today(), draft.note.trim()))
        val updated = if (draft.deliverAfter) paid.copy(status = OrderStatus.Delivered) else paid
        val archive = if (draft.deliverAfter) tasks.archiveWrites(state.value.tasks) else emptyList()
        tasks.write(OrderWrites.order(updated) + archive)
        closeCollect()
    }

    fun deliverWithoutCollecting() {
        closeCollect()
        setStatus(OrderStatus.Delivered)
    }

    /**
     * Toucher une étape de la barre corrige le statut (retour en arrière compris). Une commande
     * livrée archive ses tâches dans la même écriture.
     */
    fun setStatus(status: OrderStatus) {
        val order = state.value.order ?: return
        if (order.status == status) return
        val archive = if (status == OrderStatus.Delivered) tasks.archiveWrites(state.value.tasks) else emptyList()
        tasks.write(OrderWrites.order(order.copy(status = status)) + archive)
    }

    // Tâches

    fun toggleTasks() = ui.update { it.copy(tasksCollapsed = !it.tasksCollapsed) }

    fun toggleArchived() = ui.update { it.copy(showArchived = !it.showArchived) }

    /** Échéance proposée : la veille de l'essayage, sinon de la livraison, sinon dans 3 jours. */
    private fun defaultDue(): LocalDate {
        val order = state.value.order
        val anchor = order?.fittingDate ?: order?.deliveryDate
        val candidate = anchor?.plus(DatePeriod(days = -1)) ?: today().plus(DatePeriod(days = 3))
        return if (candidate < today()) today() else candidate
    }

    fun newTask() = ui.update { it.copy(sheet = TaskDraft(dueDate = defaultDue())) }

    fun openTask(task: Task) = ui.update {
        it.copy(
            sheet = TaskDraft(
                id = task.id, title = task.title, assigneeId = task.assigneeId, dueDate = task.dueDate, dueTime = task.dueTime,
                note = task.note, status = task.status, cancelReason = task.cancelReason, archived = task.archived,
            )
        )
    }

    fun closeTask() = ui.update { it.copy(sheet = null) }

    fun updateTask(change: (TaskDraft) -> TaskDraft) = ui.update { it.copy(sheet = it.sheet?.let(change)) }

    /** Toucher le statut d'une tâche la fait avancer : À faire → En cours → Fait. */
    fun advanceTask(task: Task) {
        task.status.next?.let { tasks.saveTask(task.copy(status = it)) }
    }

    // Saisies de la fiche Tâche une par une (interface iPhone).
    fun setTaskTitle(text: String) = updateTask { it.copy(title = text.take(60)) }
    fun setTaskAssignee(memberId: String?) = updateTask { it.copy(assigneeId = memberId) }
    fun setTaskDue(date: LocalDate?) = updateTask { it.copy(dueDate = date, dueTime = it.dueTime.takeIf { _ -> date != null }) }
    fun setTaskDueTime(time: LocalTime?) = updateTask { it.copy(dueTime = time) }
    fun setTaskNote(text: String) = updateTask { it.copy(note = text.take(300)) }
    fun setTaskStatus(status: TaskStatus) = updateTask { it.copy(status = status) }
    fun setTaskCancelReason(text: String) = updateTask { it.copy(cancelReason = text.take(120)) }

    fun saveTask() {
        val draft = state.value.taskSheet ?: return
        val order = state.value.order ?: return
        if (!draft.canSave) return
        val existing = state.value.tasks.firstOrNull { it.id == draft.id }
        val task = Task(
            id = existing?.id ?: Ids.newId(),
            orderId = order.id,
            orderTitle = order.title,
            clientName = order.clientName,
            title = draft.title.trim(),
            assigneeId = draft.assigneeId,
            dueDate = draft.dueDate,
            dueTime = draft.dueTime.takeIf { draft.dueDate != null },
            status = draft.status,
            note = draft.note.trim(),
            cancelReason = if (draft.status == TaskStatus.Cancelled) draft.cancelReason.trim() else "",
            archived = draft.archived,
            createdAt = existing?.createdAt ?: Ids.now(),
        )
        tasks.saveTask(task)
        closeTask()
    }

    /** Archive ou désarchive la tâche ouverte (seulement une tâche faite ou annulée). */
    fun toggleArchiveTask() {
        val draft = state.value.taskSheet ?: return
        val task = state.value.tasks.firstOrNull { it.id == draft.id } ?: return
        if (!task.archived && !task.status.closed) return
        tasks.saveTask(task.copy(archived = !task.archived))
        closeTask()
    }

    /** Suppression réservée à une tâche créée par erreur, jamais commencée. */
    fun deleteTask() {
        val draft = state.value.taskSheet ?: return
        val task = state.value.tasks.firstOrNull { it.id == draft.id } ?: return
        if (task.status != TaskStatus.Todo) return
        tasks.deleteTask(task)
        closeTask()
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
        val card = s.client?.measurements.orEmpty()
        val values = s.drafts.mapNotNull { (id, v) -> Format.resolveMeasurement(v, order.measurements[id] ?: card[id])?.let { id to it } }.toMap()
        val adjusted = values.filter { (id, v) -> card[id]?.let { it != v } == true }.keys
        val updated = order.copy(measurements = values, adjustedMeasurementIds = adjusted, measurementsValidated = s.validated)
        val newOnes = values.filterKeys { it !in card }
        val client = s.client
        if (client != null && newOnes.isNotEmpty()) {
            clients.recordMeasurements(
                client, newOnes, today(), orderId = order.id,
                extraWrites = OrderWrites.order(updated),
            )
        } else {
            orders.saveOrder(updated)
        }
        _state.update { it.copy(saved = true) }
    }
}
