package com.tela.app.feature.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.auth.PhoneRules
import com.tela.app.contacts.ContactsSource
import com.tela.app.contacts.PhoneContact
import com.tela.app.data.BodyZone
import com.tela.app.data.Client
import com.tela.app.feature.measures.cleanMeasureInput
import com.tela.app.feature.measures.invalidDrafts
import com.tela.app.data.Format
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.Order
import com.tela.app.data.OrderStatus
import com.tela.app.data.Template
import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.Ids
import com.tela.app.data.repository.OrderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** La commande « en cours » d'un client : la prochaine à livrer parmi celles non livrées. */
internal fun List<Order>.currentOrder(): Order? = firstOrNull { it.status != OrderStatus.Delivered }

private val stateTimeout = SharingStarted.WhileSubscribed(5_000)

// ---------------------------------------------------------------- 19 Clients

data class ClientRow(val client: Client, val currentOrder: Order?)

class ClientsViewModel(clients: ClientRepository, orders: OrderRepository) : ViewModel() {
    /** null tant que la liste n'est pas chargée. */
    val rows: StateFlow<List<ClientRow>?> =
        combine(clients.observeClients(), orders.observeOrders()) { all, allOrders ->
            val byClient = allOrders.groupBy { it.clientId }
            all.map { ClientRow(it, byClient[it.id].orEmpty().currentOrder()) }
        }.stateIn(viewModelScope, stateTimeout, null)
}

// ---------------------------------------------------------------- 20 Nouveau client

data class NewClientState(
    val name: String = "",
    val phoneDigits: String = "",
    /** Vrai une fois un contact importé : l'écran masque alors la carte d'import. */
    val fromContact: Boolean = false,
    val importAvailable: Boolean = false,
    /** Renseigné une fois le client enregistré : l'écran passe à « Que voulez-vous faire ? ». */
    val savedClientId: String? = null,
) {
    val canSave: Boolean
        get() = name.isNotBlank() && (phoneDigits.isEmpty() || phoneDigits.length == PhoneRules.NATIONAL_LENGTH)
}

class NewClientViewModel(
    private val clients: ClientRepository,
    contacts: ContactsSource,
) : ViewModel() {
    private val _state = MutableStateFlow(NewClientState(importAvailable = contacts.available))
    val state: StateFlow<NewClientState> = _state.asStateFlow()

    fun onNameChange(value: String) = _state.update { it.copy(name = value.take(60)) }

    fun onPhoneChange(digits: String) = _state.update { it.copy(phoneDigits = digits) }

    fun applyContact(contact: PhoneContact) = _state.update {
        it.copy(
            name = contact.name.take(60),
            phoneDigits = PhoneRules.nationalDigits(contact.phoneNumber),
            fromContact = true,
        )
    }

    fun save() {
        val s = _state.value
        if (!s.canSave || s.savedClientId != null) return
        val client = Client(
            id = Ids.newId(),
            name = s.name.trim(),
            phoneNumber = if (s.phoneDigits.isEmpty()) "" else PhoneRules.international(s.phoneDigits),
            createdAt = Ids.now(),
        )
        clients.saveClient(client)
        _state.update { it.copy(savedClientId = client.id) }
    }

    fun onNavigatedAfterSave() = _state.update { NewClientState(importAvailable = it.importAvailable) }
}

// ---------------------------------------------------------------- 21 Depuis les contacts

data class ContactRow(val contact: PhoneContact, val alreadyClient: Boolean)

data class ContactPickerState(
    val loading: Boolean = true,
    val accessDenied: Boolean = false,
    val query: String = "",
    val contacts: List<ContactRow> = emptyList(),
    val selected: PhoneContact? = null,
) {
    /** Contacts filtrés par la recherche (nom ou chiffres du numéro). */
    val visible: List<ContactRow>
        get() {
            val q = query.trim().lowercase()
            if (q.isEmpty()) return contacts
            val qDigits = q.filter(Char::isDigit)
            return contacts.filter {
                it.contact.name.lowercase().contains(q) ||
                    (qDigits.isNotEmpty() && it.contact.phoneNumber.filter(Char::isDigit).contains(qDigits))
            }
        }
}

class ContactPickerViewModel(
    private val contacts: ContactsSource,
    private val clients: ClientRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ContactPickerState())
    val state: StateFlow<ContactPickerState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, accessDenied = false) }
        viewModelScope.launch {
            if (!contacts.requestAccess()) {
                _state.update { it.copy(loading = false, accessDenied = true) }
                return@launch
            }
            val known = clients.observeClients().first().map { it.phoneNumber }.filter { it.isNotEmpty() }.toSet()
            val rows = contacts.loadContacts().map { ContactRow(it, it.phoneNumber in known) }
            _state.update { it.copy(loading = false, contacts = rows) }
        }
    }

    fun onQueryChange(value: String) = _state.update { it.copy(query = value) }

    fun select(contact: PhoneContact) = _state.update { it.copy(selected = contact) }
}

// ---------------------------------------------------------------- 22 Fiche client

data class ClientDetailState(
    val client: Client? = null,
    val templates: List<Template> = emptyList(),
    val catalog: List<MeasurementDefinition> = emptyList(),
    val currentOrder: Order? = null,
    /** Gabarit choisi dans les puces ; null pour « Toutes ». */
    val selectedTemplateId: String? = null,
    val versionCount: Int = 0,
) {
    /** Mesures à afficher : celles du gabarit choisi, ou toutes celles déjà prises pour « Toutes ». */
    val shownMeasurements: List<MeasurementDefinition>
        get() {
            val template = templates.firstOrNull { it.id == selectedTemplateId }
            if (template != null) {
                val byId = catalog.associateBy { it.id }
                return template.measurementIds.mapNotNull(byId::get)
            }
            val values = client?.measurements.orEmpty()
            return catalog.filter { it.id in values }
        }
}

class ClientDetailViewModel(
    private val clientId: String,
    private val clients: ClientRepository,
    catalog: CatalogRepository,
    orders: OrderRepository,
) : ViewModel() {
    /** Choix de puce de l'utilisateur ; tant qu'il n'a rien touché, on suit la commande en cours. */
    private data class Selection(val touched: Boolean, val templateId: String?)

    private val selection = MutableStateFlow(Selection(touched = false, templateId = null))

    val state: StateFlow<ClientDetailState> = combine(
        combine(clients.observeClient(clientId), clients.observeVersions(clientId)) { c, v -> c to v.size },
        catalog.observeTemplates(),
        catalog.observeMeasurements(),
        orders.observeOrdersForClient(clientId),
        selection,
    ) { (client, versionCount), templates, defs, clientOrders, selected ->
        val current = clientOrders.currentOrder()
        // Par défaut, le gabarit de la commande en cours.
        val effective = if (selected.touched) {
            selected.templateId
        } else {
            current?.templateId?.takeIf { id -> templates.any { it.id == id } }
        }
        ClientDetailState(client, templates, defs, current, effective, versionCount)
    }.stateIn(viewModelScope, stateTimeout, ClientDetailState())

    private val _note = MutableStateFlow<String?>(null)

    /** Brouillon de la note libre ; null tant que la fiche n'est pas chargée. */
    val note: StateFlow<String?> = _note.asStateFlow()
    private var noteSave: Job? = null

    init {
        viewModelScope.launch {
            val client = clients.observeClient(clientId).filterNotNull().first()
            _note.value = client.note
        }
    }

    fun selectTemplate(id: String?) {
        selection.value = Selection(touched = true, templateId = id)
    }

    fun onNoteChange(value: String) {
        _note.value = value
        noteSave?.cancel()
        noteSave = viewModelScope.launch {
            delay(600)
            saveNote()
        }
    }

    private fun saveNote() {
        val client = state.value.client ?: return
        val text = _note.value ?: return
        if (client.note != text) clients.saveClient(client.copy(note = text))
    }

    override fun onCleared() {
        if (noteSave?.isActive == true) saveNote()
    }
}

// ---------------------------------------------------------------- Mesures (saisie simple)

data class EditMeasurementsState(
    val client: Client? = null,
    val template: Template? = null,
    val fields: List<MeasurementDefinition> = emptyList(),
    val drafts: Map<String, String> = emptyMap(),
    val collapsed: Set<BodyZone> = emptySet(),
    val saved: Boolean = false,
) {
    val invalidIds: Set<String> get() = invalidDrafts(drafts)
}

class EditMeasurementsViewModel(
    private val clientId: String,
    private val templateId: String?,
    private val clients: ClientRepository,
    private val catalog: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(EditMeasurementsState())
    val state: StateFlow<EditMeasurementsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val client = clients.observeClient(clientId).filterNotNull().first()
            val defs = catalog.observeMeasurements().first { it.isNotEmpty() }
            val template = templateId?.let { id -> catalog.observeTemplates().first().firstOrNull { it.id == id } }
            val fields = if (template != null) {
                val byId = defs.associateBy { it.id }
                template.measurementIds.mapNotNull(byId::get)
            } else {
                defs
            }
            _state.value = EditMeasurementsState(
                client = client,
                template = template,
                fields = fields,
                drafts = fields.associate { d -> d.id to (client.measurements[d.id]?.let(Format::measurement) ?: "") },
            )
        }
    }

    fun onChange(id: String, value: String) = _state.update { it.copy(drafts = it.drafts + (id to cleanMeasureInput(value))) }

    fun toggleZone(zone: BodyZone) = _state.update {
        it.copy(collapsed = if (zone in it.collapsed) it.collapsed - zone else it.collapsed + zone)
    }

    fun save() {
        val s = _state.value
        val client = s.client ?: return
        if (s.invalidIds.isNotEmpty()) return
        // Nouvelle version des mesures : l'ancienne reste dans l'historique.
        val changes = s.fields.associate { d -> d.id to Format.resolveMeasurement(s.drafts[d.id].orEmpty(), client.measurements[d.id]) }
        clients.recordMeasurements(client, changes, Clock.System.todayIn(TimeZone.currentSystemDefault()))
        _state.update { it.copy(saved = true) }
    }
}
