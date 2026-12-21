package com.tela.app.feature.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.data.Client
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.MemberStatus
import com.tela.app.data.Order
import com.tela.app.data.OrderGroup
import com.tela.app.data.Template
import com.tela.app.data.memberStatus
import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.GroupRepository
import com.tela.app.data.repository.Ids
import com.tela.app.data.repository.OrderRepository
import com.tela.app.data.Payment
import com.tela.app.feature.order.AdvanceChoice
import com.tela.app.feature.orders.CollectDraft
import com.tela.app.feature.order.PaymentDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** Clients correspondant à une recherche (nom ou chiffres du numéro). */
internal fun List<Client>.matching(query: String): List<Client> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return this
    val digits = q.filter(Char::isDigit)
    return filter { it.name.lowercase().contains(q) || (digits.isNotEmpty() && it.phoneNumber.contains(digits)) }
}

// ---------------------------------------------------------------- 15 Nom du groupe, 16 Responsable

data class NewGroupState(
    val name: String = "",
    val query: String = "",
    val clients: List<Client> = emptyList(),
    val payerId: String? = null,
    /** Renseigné une fois le groupe créé : l'écran passe aux membres (17). */
    val createdGroupId: String? = null,
) {
    /** Clients proposés comme responsable : récents d'abord, filtrés par la recherche. */
    val payerChoices: List<Client> get() = clients.matching(query).take(if (query.isBlank()) 6 else 30)
}

class NewGroupViewModel(
    clients: ClientRepository,
    private val groups: GroupRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(NewGroupState())
    val state: StateFlow<NewGroupState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            clients.observeClients().collect { all ->
                _state.update { it.copy(clients = all.sortedByDescending { c -> c.createdAt }) }
            }
        }
    }

    fun onName(value: String) = _state.update { it.copy(name = value.take(60)) }

    fun onQuery(value: String) = _state.update { it.copy(query = value) }

    fun selectPayer(id: String) = _state.update { it.copy(payerId = id) }

    fun create() {
        val s = _state.value
        if (s.name.isBlank() || s.createdGroupId != null) return
        val group = OrderGroup(id = Ids.newId(), name = s.name.trim(), payerClientId = s.payerId, createdAt = Ids.now())
        groups.saveGroup(group)
        _state.update { it.copy(createdGroupId = group.id) }
    }
}

// ---------------------------------------------------------------- 17 Membres et 18 Ajouter un membre

/** Feuille « Ajouter un membre » : un client existant ou à créer, un rôle libre, un gabarit. */
data class MemberDraft(
    val query: String = "",
    val clientId: String? = null,
    val role: String = "",
    val templateId: String? = null,
) {
    /** Nom du client à créer, si la recherche ne correspond à personne de choisi. */
    val newClientName: String? get() = query.trim().takeIf { clientId == null && it.length >= 2 }
    val canAdd: Boolean get() = (clientId != null || newClientName != null) && templateId != null
}

data class MemberRow(val order: Order, val client: Client?, val adjustments: List<Pair<MeasurementDefinition, Double>>)

data class GroupState(
    val today: LocalDate,
    val group: OrderGroup? = null,
    val payer: Client? = null,
    val members: List<MemberRow> = emptyList(),
    val clients: List<Client> = emptyList(),
    val templates: List<Template> = emptyList(),
    val sheet: MemberDraft? = null,
    val deliverySheet: Boolean = false,
    val collect: CollectDraft? = null,
) {
    val measuredCount: Int get() = members.count { it.order.memberStatus != MemberStatus.Waiting }

    /** Rôles déjà saisis dans ce groupe, proposés à nouveau dans la feuille. */
    val knownRoles: List<String>
        get() = members.mapNotNull { it.order.groupRole?.trim()?.takeIf(String::isNotEmpty) }.distinct()

    val sheetMatches: List<Client>
        get() {
            val q = sheet?.query.orEmpty()
            if (q.isBlank()) return emptyList()
            val inGroup = members.map { it.order.clientId }.toSet()
            return clients.matching(q).filter { it.id !in inGroup }.take(5)
        }
}

class GroupViewModel(
    private val groupId: String,
    private val groups: GroupRepository,
    private val orders: OrderRepository,
    private val clients: ClientRepository,
    catalog: CatalogRepository,
) : ViewModel() {
    private val ui = MutableStateFlow(Pair<MemberDraft?, Boolean>(null, false))
    private val collect = MutableStateFlow<CollectDraft?>(null)

    val state: StateFlow<GroupState> = combine(
        groups.observeGroup(groupId),
        orders.observeOrdersForGroup(groupId),
        clients.observeClients(),
        combine(catalog.observeTemplates(), catalog.observeMeasurements()) { t, m -> t to m },
        combine(ui, collect) { u, c -> u to c },
    ) { group, members, allClients, (templates, defs), (u, collectDraft) ->
        val (sheet, deliverySheet) = u
        val byId = allClients.associateBy { it.id }
        val defsById = defs.associateBy { it.id }
        GroupState(
            today = today(),
            group = group,
            payer = group?.payerClientId?.let(byId::get),
            members = members.sortedBy { it.createdAt }.map { o ->
                val card = byId[o.clientId]?.measurements.orEmpty()
                // Écarts avec la fiche : « bras +2 cm ».
                val adjustments = o.adjustedMeasurementIds.mapNotNull { id ->
                    val def = defsById[id] ?: return@mapNotNull null
                    val diff = (o.measurements[id] ?: return@mapNotNull null) - (card[id] ?: return@mapNotNull null)
                    def to diff
                }
                MemberRow(o, byId[o.clientId], adjustments)
            },
            clients = allClients.sortedByDescending { it.createdAt },
            templates = templates,
            sheet = sheet,
            deliverySheet = deliverySheet,
            collect = collectDraft,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GroupState(today()))

    // Encaissement : versement du responsable qui paie pour le groupe.

    fun openCollect() {
        val group = state.value.group ?: return
        if (group.remainingToPay > 0) collect.value = CollectDraft.of(group.remainingToPay)
    }

    fun updateCollect(draft: CollectDraft) {
        collect.value = draft
    }

    fun closeCollect() {
        collect.value = null
    }

    fun saveCollect() {
        val draft = collect.value ?: return
        val group = state.value.group ?: return
        if (!draft.valid) return
        groups.saveGroup(group.copy(payments = group.payments + Payment(Ids.newId(), draft.amount, today(), draft.note.trim())))
        closeCollect()
    }

    // Livraison

    fun openDelivery() = ui.update { it.copy(second = true) }

    fun closeDelivery() = ui.update { it.copy(second = false) }

    fun setDelivery(date: LocalDate?) {
        val s = state.value
        val group = s.group ?: return
        groups.setDelivery(group, s.members.map { it.order }, date)
    }

    fun defaultDelivery(): LocalDate = state.value.group?.deliveryDate ?: today().plus(DatePeriod(days = 21))

    // Feuille « Ajouter un membre »

    fun openSheet() = ui.update {
        it.copy(first = MemberDraft(templateId = state.value.templates.firstOrNull()?.id))
    }

    fun closeSheet() = ui.update { it.copy(first = null) }

    private fun updateSheet(change: (MemberDraft) -> MemberDraft) = ui.update { it.copy(first = it.first?.let(change)) }

    fun onSheetQuery(value: String) = updateSheet { it.copy(query = value, clientId = null) }

    fun onSheetClient(client: Client) = updateSheet { it.copy(clientId = client.id, query = client.name) }

    fun onSheetRole(value: String) = updateSheet { it.copy(role = value.take(40)) }

    fun onSheetTemplate(id: String) = updateSheet { it.copy(templateId = id) }

    fun addMember() {
        val s = state.value
        val draft = s.sheet ?: return
        val group = s.group ?: return
        if (!draft.canAdd) return
        val template = s.templates.firstOrNull { it.id == draft.templateId } ?: return
        // Client tapé dans la recherche et absent du carnet : créé tout de suite, sans numéro.
        val client = draft.clientId?.let { id -> s.clients.firstOrNull { it.id == id } }
            ?: Client(id = Ids.newId(), name = draft.newClientName ?: return, createdAt = Ids.now()).also(clients::saveClient)
        orders.saveOrder(
            Order(
                id = Ids.newId(),
                clientId = client.id,
                clientName = client.name,
                title = template.name,
                templateId = template.id,
                deliveryDate = group.deliveryDate,
                groupId = group.id,
                groupRole = draft.role.trim().ifEmpty { null },
                createdAt = Ids.now(),
            )
        )
        closeSheet()
    }
}

// ---------------------------------------------------------------- Paiement du groupe

data class GroupPaymentState(val group: OrderGroup? = null, val payment: PaymentDraft = PaymentDraft(), val saved: Boolean = false)

class GroupPaymentViewModel(groupId: String, private val groups: GroupRepository) : ViewModel() {
    private val _state = MutableStateFlow(GroupPaymentState())
    val state: StateFlow<GroupPaymentState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val group = groups.observeGroup(groupId).filterNotNull().first()
            _state.value = GroupPaymentState(group, PaymentDraft.of(group.price, group.advance))
        }
    }

    fun onKey(key: String) = _state.update { it.copy(payment = it.payment.key(key)) }

    fun onAdvance(choice: AdvanceChoice) = _state.update { it.copy(payment = it.payment.copy(advanceChoice = choice)) }

    fun setPrice(text: String) = _state.update { it.copy(payment = it.payment.withPrice(text)) }

    fun setCustomAdvance(text: String) = _state.update { it.copy(payment = it.payment.withCustomAdvance(text)) }

    /** « Valider le groupe » : prix global et avance du responsable enregistrés. */
    fun save() {
        val s = _state.value
        val group = s.group ?: return
        if (s.payment.price <= 0) return
        groups.saveGroup(group.copy(price = s.payment.price, advance = s.payment.advance, confirmed = true))
        _state.update { it.copy(saved = true) }
    }
}
