package com.tela.app.feature.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.data.BodyZone
import com.tela.app.data.Client
import com.tela.app.data.Workshop
import com.tela.app.data.repository.WorkshopRepository
import com.tela.app.data.repository.OrderWrites
import com.tela.app.feature.measures.cleanMeasureInput
import com.tela.app.feature.measures.invalidDrafts
import com.tela.app.data.Fabric
import com.tela.app.data.Format
import com.tela.app.data.Mappers
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.Order
import com.tela.app.data.Template
import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.Ids
import com.tela.app.data.repository.OrderRepository
import com.tela.app.data.store.Collections
import com.tela.app.data.store.Write
import com.tela.app.photos.PhotoStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import com.tela.app.data.Fitting
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Mesure dont la valeur relevée change celle de la fiche client (écran 14). */
data class Adjustment(val definition: MeasurementDefinition, val before: Double, val after: Double)


data class NewOrderState(
    val today: LocalDate,
    // 01 Client
    val clients: List<Client> = emptyList(),
    val recentClientIds: List<String> = emptyList(),
    val clientQuery: String = "",
    val client: Client? = null,
    /** Vrai si le client était imposé à l'ouverture (depuis sa fiche) : l'écran 01 est sauté. */
    val clientPreset: Boolean = false,
    // 02 Modèle
    val templates: List<Template> = emptyList(),
    val catalog: List<MeasurementDefinition> = emptyList(),
    val templateId: String? = null,
    // 03 Tissu
    val fabricLibrary: List<Fabric> = emptyList(),
    val fabric: Fabric? = null,
    val fabricSheet: Fabric? = null,
    val photosAvailable: Boolean = false,
    // 04 Mesures
    /** Saisies de l'affichage « Toutes », par mesure. */
    val allDrafts: Map<String, String> = emptyMap(),
    val collapsedZones: Set<BodyZone> = emptySet(),
    val values: Map<String, Double> = emptyMap(),
    // 05 Livraison
    val deliveryDate: LocalDate? = null,
    val fittingDate: LocalDate? = null,
    val fittingTime: LocalTime? = null,
    val deliveryTime: LocalTime? = null,
    val deliveryTimeSheet: Boolean = false,
    val fittingSheet: Boolean = false,
    val ordersPerDay: Map<LocalDate, Int> = emptyMap(),
    // 06 Paiement
    val payment: PaymentDraft = PaymentDraft(),
    // 14 Validation
    val adjustmentSheet: Boolean = false,
    val updateClientCard: Boolean = false,
    val savedOrderId: String? = null,
) {
    val template: Template? get() = templates.firstOrNull { it.id == templateId }

    /** Clients affichés à l'écran 01 : les récents, ou ceux qui correspondent à la recherche. */
    val clientChoices: List<Client>
        get() {
            val q = clientQuery.trim().lowercase()
            if (q.isEmpty()) {
                val byId = clients.associateBy { it.id }
                return recentClientIds.mapNotNull(byId::get).take(5)
            }
            val digits = q.filter(Char::isDigit)
            return clients.filter {
                it.name.lowercase().contains(q) || (digits.isNotEmpty() && it.phoneNumber.contains(digits))
            }
        }

    /** Mesures à relever, dans l'ordre du gabarit. */
    val fields: List<MeasurementDefinition>
        get() {
            val byId = catalog.associateBy { it.id }
            return template?.measurementIds?.mapNotNull(byId::get).orEmpty()
        }


    val invalidDrafts: Set<String> get() = invalidDrafts(allDrafts)

    fun prefill(def: MeasurementDefinition): Double? = original(def.id)

    /** Valeur de départ d'une mesure : déjà saisie pour cette commande, sinon celle de la fiche. */
    fun original(id: String): Double? = values[id] ?: client?.measurements?.get(id)

    val price: Long get() = payment.price
    val advance: Long get() = payment.advance
    val remaining: Long get() = payment.remaining

    val title: String
        get() {
            val model = template?.name.orEmpty()
            val fabricName = fabric?.name?.trim().orEmpty()
            return if (fabricName.isEmpty()) model else "$model en ${fabricName.lowercase()}"
        }

    /** Mesures qui changent une valeur de la fiche (les nouvelles mesures sont ajoutées sans question). */
    val adjustments: List<Adjustment>
        get() = fields.mapNotNull { def ->
            val before = client?.measurements?.get(def.id) ?: return@mapNotNull null
            val after = values[def.id] ?: return@mapNotNull null
            if (before == after) null else Adjustment(def, before, after)
        }

    val otherDeliveriesThatDay: Int get() = deliveryDate?.let { ordersPerDay[it] } ?: 0
}

class NewOrderViewModel(
    presetClientId: String?,
    private val clients: ClientRepository,
    catalog: CatalogRepository,
    private val orders: OrderRepository,
    photos: PhotoStore,
    private val workshops: WorkshopRepository,
) : ViewModel() {
    private var workshop: Workshop? = null
    private val photoStore = photos
    private val _state = MutableStateFlow(
        NewOrderState(
            today = Clock.System.todayIn(TimeZone.currentSystemDefault()),
            clientPreset = presetClientId != null,
            photosAvailable = photos.available,
        )
    )
    val state: StateFlow<NewOrderState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(clients.observeClients(), orders.observeOrders()) { all, allOrders -> all to allOrders }
                .collect { (all, allOrders) ->
                    // Clients récents : ceux des dernières commandes, puis les derniers créés.
                    val recent = (allOrders.sortedByDescending { it.createdAt }.map { it.clientId } +
                        all.sortedByDescending { it.createdAt }.map { it.id }).distinct()
                    val library = allOrders.sortedByDescending { it.createdAt }
                        .mapNotNull { it.fabric?.takeIf { f -> f.name.isNotBlank() } }
                        .distinctBy { it.photo ?: it.name.lowercase() }
                    val perDay = allOrders.mapNotNull { it.deliveryDate }.groupingBy { it }.eachCount()
                    _state.update { s ->
                        // Client choisi tenu à jour ; sinon celui imposé à l'ouverture.
                        val selected = if (s.client != null) {
                            all.firstOrNull { it.id == s.client.id } ?: s.client
                        } else {
                            presetClientId?.let { id -> all.firstOrNull { it.id == id } }
                        }
                        s.copy(clients = all, recentClientIds = recent, fabricLibrary = library, ordersPerDay = perDay, client = selected)
                    }
                }
        }
        viewModelScope.launch {
            workshops.observeWorkshop().collect { w ->
                workshop = w
            }
        }
        viewModelScope.launch {
            combine(catalog.observeTemplates(), catalog.observeMeasurements()) { t, m -> t to m }.collect { (t, m) ->
                _state.update { it.copy(templates = t, catalog = m) }
            }
        }
    }

    // 01 Client

    fun onClientQuery(value: String) = _state.update { it.copy(clientQuery = value) }

    fun selectClient(client: Client) = _state.update { it.copy(client = client, values = emptyMap()) }

    fun selectClientById(id: String) {
        val known = _state.value.clients.firstOrNull { it.id == id }
        if (known != null) {
            selectClient(known)
        } else {
            // Client tout juste créé : il arrive dans la liste un instant plus tard.
            viewModelScope.launch {
                clients.observeClient(id).collect { c -> if (c != null && _state.value.client?.id != id) selectClient(c) }
            }
        }
    }

    // 02 Modèle

    fun selectTemplate(id: String) = _state.update {
        if (it.templateId == id) it else it.copy(templateId = id, values = emptyMap())
    }

    // 03 Tissu

    fun selectFabric(fabric: Fabric) = _state.update { it.copy(fabric = fabric) }

    fun takeFabricPhoto() {
        viewModelScope.launch {
            val id = photoStore.takePhoto() ?: return@launch
            _state.update { it.copy(fabricSheet = Fabric(name = "", photo = id, providedByClient = true)) }
        }
    }

    fun newFabricWithoutPhoto() = _state.update { it.copy(fabricSheet = Fabric(name = "", providedByClient = true)) }

    fun onFabricSheetName(value: String) = _state.update { it.copy(fabricSheet = it.fabricSheet?.copy(name = value.take(40))) }

    fun onFabricSheetProvided(value: Boolean) =
        _state.update { it.copy(fabricSheet = it.fabricSheet?.copy(providedByClient = value)) }

    fun saveFabricSheet() = _state.update {
        val draft = it.fabricSheet ?: return@update it
        if (draft.name.isBlank()) it else it.copy(fabric = draft.copy(name = draft.name.trim()), fabricSheet = null)
    }

    fun closeFabricSheet() = _state.update { it.copy(fabricSheet = null) }

    // 04 Mesures

    /** À l'arrivée sur l'écran 10 : saisies pré-remplies avec les valeurs connues. */
    fun startMeasures() = _state.update { s ->
        s.copy(allDrafts = s.fields.associate { d -> d.id to (s.prefill(d)?.let(Format::measurement) ?: "") })
    }

    fun onAllChange(id: String, value: String) = _state.update { it.copy(allDrafts = it.allDrafts + (id to cleanMeasureInput(value))) }

    fun toggleZone(zone: BodyZone) = _state.update {
        it.copy(collapsedZones = if (zone in it.collapsedZones) it.collapsedZones - zone else it.collapsedZones + zone)
    }

    /** Valide le formulaire des mesures ; renvoie faux si une saisie est invalide. */
    fun finishAll(): Boolean {
        val s = _state.value
        if (s.invalidDrafts.isNotEmpty()) return false
        val values = s.allDrafts.mapNotNull { (id, v) -> Format.resolveMeasurement(v, s.original(id))?.let { id to it } }.toMap()
        _state.update { it.copy(values = values) }
        return true
    }

    // 05 Livraison

    fun selectDelivery(date: LocalDate) = _state.update { it.copy(deliveryDate = date) }

    fun clearDelivery() = _state.update { it.copy(deliveryDate = null, deliveryTime = null, fittingDate = null, fittingTime = null) }

    fun selectDeliveryTime(time: LocalTime?) = _state.update { it.copy(deliveryTime = time) }

    fun openDeliveryTime() = _state.update { it.copy(deliveryTimeSheet = true) }

    fun closeDeliveryTime() = _state.update { it.copy(deliveryTimeSheet = false) }

    fun selectFittingTime(time: LocalTime?) = _state.update { it.copy(fittingTime = time) }

    fun openFittingSheet() = _state.update {
        it.copy(fittingSheet = true, fittingDate = it.fittingDate ?: defaultFitting(it))
    }

    private fun defaultFitting(s: NewOrderState): LocalDate {
        val delivery = s.deliveryDate ?: s.today.plus(DatePeriod(days = 14))
        val candidate = delivery.plus(DatePeriod(days = -7))
        return if (candidate < s.today) s.today else candidate
    }

    fun selectFitting(date: LocalDate) = _state.update { it.copy(fittingDate = date) }

    fun closeFittingSheet() = _state.update { it.copy(fittingSheet = false) }

    fun removeFitting() = _state.update { it.copy(fittingDate = null, fittingTime = null, fittingSheet = false) }

    /** Date de livraison proposée à l'arrivée sur l'écran 11 : dans deux semaines. */
    fun ensureDeliveryDefault() = _state.update {
        if (it.deliveryDate != null) it else it.copy(deliveryDate = it.today.plus(DatePeriod(days = 14)))
    }

    // 06 Paiement

    fun onPriceKey(key: String) = _state.update { it.copy(payment = it.payment.key(key)) }

    fun selectAdvance(choice: AdvanceChoice) = _state.update { it.copy(payment = it.payment.copy(advanceChoice = choice)) }

    fun setPrice(text: String) = _state.update { it.copy(payment = it.payment.withPrice(text)) }

    fun setCustomAdvance(text: String) = _state.update { it.copy(payment = it.payment.withCustomAdvance(text)) }

    // 07 Récapitulatif et 14 Validation

    fun confirm() {
        val s = _state.value
        if (s.adjustments.isNotEmpty() && !s.adjustmentSheet) {
            _state.update { it.copy(adjustmentSheet = true) }
            return
        }
        save()
    }

    fun chooseUpdateCard(update: Boolean) = _state.update { it.copy(updateClientCard = update) }

    fun closeAdjustmentSheet() = _state.update { it.copy(adjustmentSheet = false) }

    private fun save() {
        val s = _state.value
        val client = s.client ?: return
        if (s.savedOrderId != null) return
        val adjustedIds = s.adjustments.map { it.definition.id }.toSet()
        val order = Order(
            id = Ids.newId(),
            clientId = client.id,
            clientName = client.name,
            title = s.title,
            templateId = s.templateId,
            fabric = s.fabric,
            measurements = s.values,
            adjustedMeasurementIds = if (s.updateClientCard) emptySet() else adjustedIds,
            fittings = listOfNotNull(s.fittingDate?.let { Fitting(it, s.fittingTime) }),
            deliveryDate = s.deliveryDate,
            deliveryTime = s.deliveryTime,
            price = s.price,
            advance = s.advance,
            createdAt = Ids.now(),
        )
        // La fiche reçoit une nouvelle version : les nouvelles mesures toujours, les mesures
        // ajustées seulement si le tailleur l'a choisi. La commande part dans la même écriture.
        val cardChanges = s.values.filterKeys { s.updateClientCard || it !in adjustedIds }
        clients.recordMeasurements(
            client = client,
            changes = cardChanges,
            takenOn = s.today,
            orderId = order.id,
            extraWrites = OrderWrites.order(order),
        )
        _state.update { it.copy(adjustmentSheet = false, savedOrderId = order.id) }
    }
}
