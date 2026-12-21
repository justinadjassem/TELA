@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.tela.app.data.repository

import com.tela.app.data.Client
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import com.tela.app.data.withFinance
import com.tela.app.data.Session
import com.tela.app.data.Permissions
import com.tela.app.data.Finance
import com.tela.app.data.Access
import com.tela.app.data.DefaultCatalog
import com.tela.app.data.Mappers
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.MeasurementVersion
import com.tela.app.data.Order
import com.tela.app.data.OrderGroup
import com.tela.app.data.Apprenticeship
import com.tela.app.data.DefaultApprenticeRole
import com.tela.app.data.Role
import com.tela.app.data.SalaryPayment
import com.tela.app.data.Task
import com.tela.app.data.TaskStatus
import com.tela.app.data.TeamMember
import com.tela.app.data.Template
import com.tela.app.data.Workshop
import com.tela.app.data.store.Collections
import com.tela.app.data.store.DocumentStore
import com.tela.app.data.store.Filter
import com.tela.app.data.store.Write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlin.random.Random
import kotlin.time.Clock

/** Génère des identifiants de document sans attendre le serveur (utile hors connexion). */
object Ids {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

    fun newId(): String = buildString(20) { repeat(20) { append(ALPHABET[Random.nextInt(ALPHABET.length)]) } }

    fun now(): Long = Clock.System.now().toEpochMilliseconds()
}

/**
 * Écritures d'une commande ou d'un groupe : le document lui-même, et ses montants à part
 * (« finances ») si la personne connectée y a droit. Sans ce droit, les montants ne sont ni lus
 * ni réécrits : une personne de l'équipe ne peut pas les effacer en changeant un statut.
 */
object OrderWrites {
    fun order(o: Order): List<Write> = buildList {
        add(Write.Set(Collections.ORDERS, o.id, Mappers.orderToMap(o)))
        if (Session.finances) add(Write.Set(Collections.FINANCES, o.id, Mappers.financeToMap("order", o.price, o.advance, o.payments)))
    }

    fun group(g: OrderGroup): List<Write> = buildList {
        add(Write.Set(Collections.GROUPS, g.id, Mappers.groupToMap(g)))
        if (Session.finances) add(Write.Set(Collections.FINANCES, g.id, Mappers.financeToMap("group", g.price, g.advance, g.payments)))
    }
}

/** Vrai tant que la personne connectée peut voir les montants (suit les changements de droits). */
private fun DocumentStore.financesAllowed(): Flow<Boolean> =
    access.map { it !is Access.Staff || it.permissions.finances }.distinctUntilChanged()

/** Montants des commandes et des groupes, par identifiant ; vide sans le droit « finances ». */
private fun DocumentStore.observeFinances(): Flow<Map<String, Finance>> = financesAllowed().flatMapLatest { allowed ->
    if (!allowed) flowOf(emptyMap())
    else observeCollection(Collections.FINANCES).map { docs -> docs.associate { it.id to Mappers.financeFromMap(it.data) } }
}

private fun DocumentStore.observeFinance(id: String): Flow<Finance?> = financesAllowed().flatMapLatest { allowed ->
    if (!allowed) flowOf(null)
    else observeDocument(Collections.FINANCES, id).map { it?.let { d -> Mappers.financeFromMap(d.data) } }
}

sealed interface KnownName {
    data object Yes : KnownName
    data object No : KnownName
    /** Atelier illisible (hors connexion) : on ne sait pas. */
    data object Unknown : KnownName
}

class WorkshopRepository(private val store: DocumentStore) {
    fun observeWorkshop(): Flow<Workshop?> = store.observeRoot().map { it?.let(Mappers::workshopFromMap) }

    /**
     * Le nom de la personne connectée est-il connu ? Oui pour une personne de l'équipe (fiche créée
     * par le patron) ou un atelier qui a déjà un nom ; non à la première connexion d'un patron.
     */
    suspend fun knownName(): KnownName {
        if (store.access.first { it != Access.Unknown } is Access.Staff) return KnownName.Yes
        val root = try {
            store.getRoot()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return KnownName.Unknown
        }
        val name = root?.let(Mappers::workshopFromMap)?.ownerName.orEmpty()
        return if (name.isNotBlank()) KnownName.Yes else KnownName.No
    }

    /** Enregistre un réglage de l'atelier (affichage de la prise de mesures, par exemple). */
    fun saveWorkshop(workshop: Workshop) = store.write(listOf(Write.Set(null, null, Mappers.workshopToMap(workshop))))

    /**
     * Crée l'atelier et son catalogue par défaut à la première connexion. Sans effet si l'atelier
     * existe déjà, sauf pour compléter un nom resté vide.
     */
    suspend fun ensureWorkshop(ownerName: String, phoneNumber: String) {
        // Une personne de l'équipe travaille dans l'atelier de son patron : rien à créer.
        if (store.access.first { it != Access.Unknown } !is Access.Owner) return
        val existing = store.getRoot()?.let(Mappers::workshopFromMap)
        if (existing != null) {
            if (existing.ownerName.isBlank() && ownerName.isNotBlank()) {
                store.write(listOf(Write.Set(null, null, Mappers.workshopToMap(existing.copy(ownerName = ownerName)))))
            }
            return
        }
        val workshop = Workshop(ownerName = ownerName, phoneNumber = phoneNumber, createdAt = Ids.now())
        store.write(
            buildList {
                add(Write.Set(null, null, Mappers.workshopToMap(workshop)))
                DefaultCatalog.measurements.forEach {
                    add(Write.Set(Collections.MEASUREMENTS, it.id, Mappers.measurementToMap(it)))
                }
                DefaultCatalog.templates.forEach {
                    add(Write.Set(Collections.TEMPLATES, it.id, Mappers.templateToMap(it)))
                }
            }
        )
    }
}

class CatalogRepository(private val store: DocumentStore) {
    fun observeMeasurements(): Flow<List<MeasurementDefinition>> =
        store.observeCollection(Collections.MEASUREMENTS).map { docs ->
            docs.map { Mappers.measurementFromMap(it.id, it.data) }.sortedBy { it.position }
        }

    fun observeTemplates(): Flow<List<Template>> =
        store.observeCollection(Collections.TEMPLATES).map { docs ->
            docs.map { Mappers.templateFromMap(it.id, it.data) }.sortedBy { it.position }
        }

    fun saveMeasurement(measurement: MeasurementDefinition) =
        store.write(listOf(Write.Set(Collections.MEASUREMENTS, measurement.id, Mappers.measurementToMap(measurement))))

    fun saveTemplate(template: Template) =
        store.write(listOf(Write.Set(Collections.TEMPLATES, template.id, Mappers.templateToMap(template))))

    fun deleteTemplate(id: String) = store.write(listOf(Write.Delete(Collections.TEMPLATES, id)))
}

class ClientRepository(private val store: DocumentStore) {
    /** Versions des mesures d'un client, la plus récente d'abord. */
    fun observeVersions(clientId: String): Flow<List<MeasurementVersion>> =
        store.observeCollection(Collections.MEASUREMENT_VERSIONS, Filter("clientId", clientId)).map { docs ->
            docs.map { Mappers.versionFromMap(it.id, it.data) }.sortedByDescending { it.createdAt }
        }

    /**
     * Enregistre de nouvelles valeurs de mesures sans rien écraser : une nouvelle version est
     * ajoutée et la fiche client pointe dessus. [changes] : valeur par mesure, null pour retirer
     * une mesure de la référence. Renvoie le client à jour (inchangé s'il n'y a rien de nouveau).
     */
    fun recordMeasurements(
        client: Client,
        changes: Map<String, Double?>,
        takenOn: LocalDate,
        orderId: String? = null,
        extraWrites: List<Write> = emptyList(),
    ): Client {
        val merged = client.measurements.toMutableMap()
        changes.forEach { (id, value) -> if (value == null) merged.remove(id) else merged[id] = value }
        if (merged == client.measurements) {
            if (extraWrites.isNotEmpty()) store.write(extraWrites)
            return client
        }
        val writes = mutableListOf<Write>()
        // Fiche antérieure au versionnage : ses valeurs deviennent la première version.
        if (client.currentVersionId == null && client.measurements.isNotEmpty()) {
            val legacy = MeasurementVersion(
                id = Ids.newId(),
                clientId = client.id,
                values = client.measurements,
                takenOn = client.measurementsUpdatedOn ?: takenOn,
                createdAt = Ids.now() - 1,
            )
            writes += Write.Set(Collections.MEASUREMENT_VERSIONS, legacy.id, Mappers.versionToMap(legacy))
        }
        val version = MeasurementVersion(
            id = Ids.newId(),
            clientId = client.id,
            values = merged,
            takenOn = takenOn,
            createdAt = Ids.now(),
            orderId = orderId,
        )
        val updated = client.copy(measurements = merged, measurementsUpdatedOn = takenOn, currentVersionId = version.id)
        writes += Write.Set(Collections.MEASUREMENT_VERSIONS, version.id, Mappers.versionToMap(version))
        writes += Write.Set(Collections.CLIENTS, client.id, Mappers.clientToMap(updated))
        store.write(writes + extraWrites)
        return updated
    }

    fun observeClients(): Flow<List<Client>> =
        store.observeCollection(Collections.CLIENTS).map { docs ->
            docs.map { Mappers.clientFromMap(it.id, it.data) }.sortedBy { it.name.lowercase() }
        }

    fun observeClient(id: String): Flow<Client?> =
        store.observeDocument(Collections.CLIENTS, id).map { it?.let { d -> Mappers.clientFromMap(d.id, d.data) } }

    fun saveClient(client: Client) =
        store.write(listOf(Write.Set(Collections.CLIENTS, client.id, Mappers.clientToMap(client))))

    fun deleteClient(id: String) = store.write(listOf(Write.Delete(Collections.CLIENTS, id)))
}

class OrderRepository(private val store: DocumentStore) {
    /** Commandes triées par date de livraison, les commandes sans date en dernier. */
    fun observeOrders(): Flow<List<Order>> = observe(null)

    fun observeOrdersForClient(clientId: String): Flow<List<Order>> = observe(Filter("clientId", clientId))

    fun observeOrdersForGroup(groupId: String): Flow<List<Order>> = observe(Filter("groupId", groupId))

    fun observeOrder(id: String): Flow<Order?> =
        combine(store.observeDocument(Collections.ORDERS, id), store.observeFinance(id)) { doc, finance ->
            doc?.let { d -> Mappers.orderFromMap(d.id, d.data).withFinance(finance) }
        }

    fun saveOrder(order: Order) = store.write(OrderWrites.order(order))

    /**
     * Enregistre la commande et, si demandé, reporte ses mesures ajustées sur la fiche client
     * (choix « Mettre à jour la fiche client permanente » de l'écran 14). Les deux écritures
     * sont faites ensemble.
     */
    fun saveOrderUpdatingClient(order: Order, client: Client) = store.write(
        OrderWrites.order(order) + Write.Set(Collections.CLIENTS, client.id, Mappers.clientToMap(client))
    )

    fun deleteOrder(id: String) = store.write(listOf(Write.Delete(Collections.ORDERS, id)))

    private fun observe(filter: Filter?): Flow<List<Order>> =
        combine(store.observeCollection(Collections.ORDERS, filter), store.observeFinances()) { docs, finances ->
            docs.map { Mappers.orderFromMap(it.id, it.data).withFinance(finances[it.id]) }
                .sortedWith(compareBy<Order>({ it.deliveryDate == null }, { it.deliveryDate }, { it.createdAt }))
        }
}

class GroupRepository(private val store: DocumentStore) {
    fun observeGroups(): Flow<List<OrderGroup>> =
        combine(store.observeCollection(Collections.GROUPS), store.observeFinances()) { docs, finances ->
            docs.map { Mappers.groupFromMap(it.id, it.data).withFinance(finances[it.id]) }.sortedByDescending { it.createdAt }
        }

    fun observeGroup(id: String): Flow<OrderGroup?> =
        combine(store.observeDocument(Collections.GROUPS, id), store.observeFinance(id)) { doc, finance ->
            doc?.let { d -> Mappers.groupFromMap(d.id, d.data).withFinance(finance) }
        }

    fun saveGroup(group: OrderGroup) = store.write(OrderWrites.group(group))

    fun deleteGroup(id: String) = store.write(listOf(Write.Delete(Collections.GROUPS, id)))

    /** Change la date de livraison du groupe et de tous ses membres, en une écriture. */
    fun setDelivery(group: OrderGroup, members: List<Order>, date: LocalDate?) = store.write(
        buildList {
            addAll(OrderWrites.group(group.copy(deliveryDate = date)))
            members.forEach { addAll(OrderWrites.order(it.copy(deliveryDate = date))) }
        }
    )
}

class TeamRepository(private val store: DocumentStore) {
    /** Toute l'équipe, anciens membres compris, triée par nom. */
    fun observeMembers(): Flow<List<TeamMember>> =
        store.observeCollection(Collections.TEAM).map { docs ->
            docs.map { Mappers.memberFromMap(it.id, it.data) }.sortedBy { it.name.lowercase() }
        }

    fun observeMember(id: String): Flow<TeamMember?> =
        store.observeDocument(Collections.TEAM, id).map { it?.let { d -> Mappers.memberFromMap(d.id, d.data) } }

    fun saveMember(member: TeamMember) =
        store.write(listOf(Write.Set(Collections.TEAM, member.id, Mappers.memberToMap(member))))

    /** Suppression douce : le membre devient « ancien membre », son historique reste. */
    fun retire(member: TeamMember, on: LocalDate, reason: String) =
        saveMember(member.copy(active = false, leftOn = on, leftReason = reason.trim()))

    fun reinstate(member: TeamMember) = saveMember(member.copy(active = true, leftOn = null, leftReason = ""))
}

class TaskRepository(private val store: DocumentStore) {
    fun observeTasksForOrder(orderId: String): Flow<List<Task>> = observe(Filter("orderId", orderId))

    fun observeTasksForMember(memberId: String): Flow<List<Task>> = observe(Filter("assigneeId", memberId))

    fun observeAllTasks(): Flow<List<Task>> = observe(null)

    /**
     * Tâches triées par échéance (sans échéance en dernier), puis par création. Une personne de
     * l'équipe ne lit que ses propres tâches : la lecture passe alors par son identifiant (seule
     * lecture permise par les règles), le reste du filtre se fait ici.
     */
    private fun observe(filter: Filter?): Flow<List<Task>> =
        store.access.map { (it as? Access.Staff)?.memberId }.distinctUntilChanged().flatMapLatest { me ->
            val query = if (me != null) Filter("assigneeId", me) else filter
            store.observeCollection(Collections.TASKS, query).map { docs ->
                docs.map { Mappers.taskFromMap(it.id, it.data) }
                    .filter { task -> me == null || filter == null || filter.matches(task) }
                    .sortedWith(compareBy<Task>({ it.dueDate == null }, { it.dueDate }, { it.createdAt }))
            }
        }

    private fun Filter.matches(task: Task): Boolean = when (field) {
        "orderId" -> task.orderId == value
        "assigneeId" -> task.assigneeId == value
        else -> true
    }

    fun saveTask(task: Task) = store.write(listOf(Write.Set(Collections.TASKS, task.id, Mappers.taskToMap(task))))

    /** Seulement pour une tâche créée par erreur (jamais commencée) ; sinon on l'annule. */
    fun deleteTask(task: Task) {
        require(task.status == TaskStatus.Todo) { "Une tâche commencée s'annule ou s'archive, elle ne s'efface pas." }
        store.write(listOf(Write.Delete(Collections.TASKS, task.id)))
    }

    /** Écritures qui archivent les tâches encore visibles d'une commande (commande livrée). */
    fun archiveWrites(tasks: List<Task>): List<Write> =
        tasks.filter { !it.archived }.map { Write.Set(Collections.TASKS, it.id, Mappers.taskToMap(it.copy(archived = true))) }

    fun write(writes: List<Write>) = store.write(writes)
}

/** Accès de l'équipe à l'app (fiche d'une personne, côté patron). */
class AccessRepository(private val store: DocumentStore) {
    /** Droits accordés à ce numéro, ou null si la personne n'a pas accès à l'app. */
    fun observe(phoneNumber: String): Flow<Permissions?> =
        store.observeDocument(Collections.STAFF, phoneNumber).map { it?.let { d -> Mappers.permissionsFromMap(d.data) } }

    suspend fun phoneAvailable(phoneNumber: String): Boolean = store.phoneAvailable(phoneNumber)

    /** Ouvre (ou met à jour) l'accès de [member] avec ces droits. */
    fun grant(member: TeamMember, permissions: Permissions) {
        val workshopId = (Session.access as? Access.Owner)?.workshopId ?: return
        store.write(
            listOf(
                Write.Set(Collections.STAFF, member.phoneNumber, Mappers.staffToMap(member.id, member.name, permissions)),
                Write.SetGlobal(Collections.STAFF_INDEX, member.phoneNumber, mapOf("workshopId" to workshopId)),
            )
        )
    }

    /** Retire l'accès lié à ce numéro. */
    fun revoke(phoneNumber: String) = store.write(
        listOf(Write.Delete(Collections.STAFF, phoneNumber), Write.DeleteGlobal(Collections.STAFF_INDEX, phoneNumber))
    )
}

/**
 * Déplace une fois pour toutes les montants des commandes et des groupes enregistrés avant la
 * séparation des finances (lancé à l'ouverture de l'app du patron ; sans effet ensuite).
 */
class FinanceMigration(private val store: DocumentStore) {
    suspend fun run() {
        if (store.access.first { it != Access.Unknown } !is Access.Owner) return
        val writes = mutableListOf<Write>()
        store.observeCollection(Collections.ORDERS).first().filter { Mappers.hasLegacyFinance(it.data) }.forEach { doc ->
            val order = Mappers.orderFromMap(doc.id, doc.data)
            writes += Write.Set(Collections.FINANCES, order.id, Mappers.financeToMap("order", order.price, order.advance, order.payments))
            writes += Write.Set(Collections.ORDERS, order.id, Mappers.orderToMap(order))
        }
        store.observeCollection(Collections.GROUPS).first().filter { Mappers.hasLegacyFinance(it.data) }.forEach { doc ->
            val group = Mappers.groupFromMap(doc.id, doc.data)
            writes += Write.Set(Collections.FINANCES, group.id, Mappers.financeToMap("group", group.price, group.advance, group.payments))
            writes += Write.Set(Collections.GROUPS, group.id, Mappers.groupToMap(group))
        }
        // Lots de 400 écritures au plus (Firestore en accepte 500 par lot).
        writes.chunked(400).forEach(store::write)
    }
}

class ApprenticeshipRepository(private val store: DocumentStore) {
    fun observe(memberId: String): Flow<Apprenticeship?> =
        store.observeDocument(Collections.APPRENTICESHIPS, memberId).map { it?.let { d -> Mappers.apprenticeshipFromMap(d.id, d.data) } }

    fun observeAll(): Flow<List<Apprenticeship>> =
        store.observeCollection(Collections.APPRENTICESHIPS).map { docs -> docs.map { Mappers.apprenticeshipFromMap(it.id, it.data) } }

    fun save(a: Apprenticeship) =
        store.write(listOf(Write.Set(Collections.APPRENTICESHIPS, a.memberId, Mappers.apprenticeshipToMap(a))))
}

class SalaryRepository(private val store: DocumentStore) {
    fun observeForMember(memberId: String): Flow<List<SalaryPayment>> =
        store.observeCollection(Collections.SALARIES, Filter("memberId", memberId)).map { docs ->
            docs.map { Mappers.salaryFromMap(it.id, it.data) }.sortedByDescending { it.month }
        }

    fun observeAll(): Flow<List<SalaryPayment>> =
        store.observeCollection(Collections.SALARIES).map { docs -> docs.map { Mappers.salaryFromMap(it.id, it.data) } }

    fun save(p: SalaryPayment) = store.write(listOf(Write.Set(Collections.SALARIES, p.id, Mappers.salaryToMap(p))))
}

class RoleRepository(private val store: DocumentStore) {
    /** Rôles de l'atelier, actifs d'abord, puis par nom. */
    fun observeRoles(): Flow<List<Role>> =
        store.observeCollection(Collections.ROLES).map { docs ->
            docs.map { Mappers.roleFromMap(it.id, it.data) }.sortedWith(compareBy({ !it.active }, { it.name.lowercase() }))
        }

    /** Crée le rôle « Apprenti » si l'atelier n'a encore aucun rôle. */
    suspend fun ensureDefaults() {
        if (observeRoles().first().isEmpty()) {
            val role = DefaultApprenticeRole.copy(createdAt = Ids.now())
            store.write(listOf(Write.Set(Collections.ROLES, role.id, Mappers.roleToMap(role))))
        }
    }

    fun saveRole(role: Role) = store.write(listOf(Write.Set(Collections.ROLES, role.id, Mappers.roleToMap(role))))

    /**
     * Renomme ou change le type d'un rôle, et met à jour d'un coup les fiches des personnes qui
     * l'ont (nom et type y sont recopiés).
     */
    fun updateRole(role: Role, members: List<TeamMember>) = store.write(
        buildList {
            add(Write.Set(Collections.ROLES, role.id, Mappers.roleToMap(role)))
            members.filter { it.roleId == role.id }.forEach {
                add(Write.Set(Collections.TEAM, it.id, Mappers.memberToMap(it.copy(role = role.name, kind = role.kind))))
            }
        }
    )
}
