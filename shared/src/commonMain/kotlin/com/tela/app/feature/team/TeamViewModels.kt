@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.tela.app.feature.team

import com.tela.app.data.Seniority
import com.tela.app.data.Promotions
import com.tela.app.data.Permissions
import com.tela.app.data.repository.AccessRepository
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.auth.PhoneRules
import com.tela.app.data.ApprenticeDocument
import com.tela.app.data.Apprenticeship
import com.tela.app.data.ExamResult
import com.tela.app.data.FeePayment
import com.tela.app.data.MemberKind
import com.tela.app.data.SalaryPayment
import com.tela.app.data.Role
import com.tela.app.data.RoleNames
import com.tela.app.data.Task
import com.tela.app.data.repository.ApprenticeshipRepository
import com.tela.app.data.repository.RoleRepository
import com.tela.app.data.repository.SalaryRepository
import com.tela.app.photos.PhotoStore
import com.tela.app.reminders.Reminder
import com.tela.app.reminders.ReminderNotifier
import com.tela.app.reminders.Reminders
import com.tela.app.reminders.monthKey
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.tela.app.data.TeamMember
import com.tela.app.data.repository.Ids
import com.tela.app.data.repository.TaskRepository
import com.tela.app.data.repository.TeamRepository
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

private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** Tâche « ouverte » : ni faite, ni annulée, ni archivée. */
internal val Task.open: Boolean get() = !archived && !status.closed

/** Création d'un rôle sans quitter une feuille : nom, type, et le rôle trop proche s'il y en a un. */
data class NewRoleDraft(val name: String = "", val kind: MemberKind = MemberKind.Collaborator, val similar: Role? = null)

/** Fiche « Ajouter / modifier une personne » : le rôle se choisit dans la liste de l'atelier. */
data class MemberDraft(
    val id: String? = null,
    val name: String = "",
    val phoneDigits: String = "",
    val roleId: String? = null,
    /** « + Nouveau rôle » ouvert dans la feuille. */
    val newRole: NewRoleDraft? = null,
) {
    val canSave: Boolean
        get() = name.isNotBlank() && (phoneDigits.isEmpty() || phoneDigits.length == PhoneRules.NATIONAL_LENGTH) &&
            (roleId != null || newRole?.name?.isNotBlank() == true)
}

internal fun MemberDraft.toMember(existing: TeamMember?, role: Role?): TeamMember =
    (existing ?: TeamMember(id = Ids.newId(), name = "", createdAt = Ids.now())).copy(
        name = name.trim(),
        phoneNumber = if (phoneDigits.isEmpty()) "" else PhoneRules.international(phoneDigits),
        roleId = role?.id,
        role = role?.name.orEmpty(),
        kind = role?.kind ?: MemberKind.Other,
    )

internal fun TeamMember.toDraft() = MemberDraft(id, name, PhoneRules.nationalDigits(phoneNumber), roleId)

/**
 * Rôle choisi ou créé dans une feuille. Renvoie null (et l'erreur dans le brouillon) si le
 * nouveau nom est trop proche d'un rôle existant.
 */
internal fun resolveRole(draft: MemberDraft, roles: List<Role>, repository: RoleRepository): Pair<Role?, MemberDraft> {
    val newRole = draft.newRole
    if (newRole == null || newRole.name.isBlank()) return roles.firstOrNull { it.id == draft.roleId } to draft
    RoleNames.findSimilar(newRole.name, roles)?.let { similar -> return null to draft.copy(newRole = newRole.copy(similar = similar)) }
    val role = Role(id = Ids.newId(), name = newRole.name.trim(), kind = newRole.kind, createdAt = Ids.now())
    repository.saveRole(role)
    return role to draft
}

// ---------------------------------------------------------------- Équipe

data class TeamState(
    val members: List<TeamMember>? = null,
    val roles: List<Role> = emptyList(),
    val openTasks: Map<String, Int> = emptyMap(),
    val formerCollapsed: Boolean = true,
    val sheet: MemberDraft? = null,
    /** Promotion et rang d'arrivée des apprentis. */
    val seniority: Map<String, Seniority> = emptyMap(),
) {
    val active: List<TeamMember> get() = members.orEmpty().filter { it.active }
    val former: List<TeamMember> get() = members.orEmpty().filter { !it.active }
}

class TeamViewModel(
    private val team: TeamRepository,
    tasks: TaskRepository,
    private val roles: RoleRepository,
    apprenticeships: ApprenticeshipRepository,
) : ViewModel() {
    private val ui = MutableStateFlow(Pair<MemberDraft?, Boolean>(null, true))

    init {
        // Le rôle « Apprenti » existe d'office.
        viewModelScope.launch { roles.ensureDefaults() }
    }

    val state: StateFlow<TeamState> = combine(
        team.observeMembers(), tasks.observeAllTasks(), roles.observeRoles(), apprenticeships.observeAll(), ui,
    ) { members, all, roleList, contracts, (sheet, collapsed) ->
        TeamState(
            members = members,
            seniority = Promotions.compute(members, contracts),
            roles = roleList,
            openTasks = all.filter { it.open && it.assigneeId != null }.groupingBy { it.assigneeId!! }.eachCount(),
            formerCollapsed = collapsed,
            sheet = sheet,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TeamState())

    fun toggleFormer() = ui.update { it.copy(second = !it.second) }

    fun newMember() = ui.update { it.copy(first = MemberDraft(roleId = state.value.roles.firstOrNull { r -> r.active }?.id)) }

    fun closeSheet() = ui.update { it.copy(first = null) }

    fun updateSheet(change: (MemberDraft) -> MemberDraft) = ui.update { it.copy(first = it.first?.let(change)) }

    fun save() {
        val draft = ui.value.first ?: return
        if (!draft.canSave) return
        val (role, checked) = resolveRole(draft, state.value.roles, roles)
        if (role == null) {
            ui.update { it.copy(first = checked) }
            return
        }
        team.saveMember(checked.toMember(null, role))
        closeSheet()
    }
}

// ---------------------------------------------------------------- Fiche d'une personne et « ses tâches »

/** Feuille ouverte sur la fiche d'une personne. */
sealed interface MemberSheet {
    data class Edit(val draft: MemberDraft) : MemberSheet
    data class Retire(val reason: String = "") : MemberSheet
    data class Payment(val amountInput: String = "", val note: String = "") : MemberSheet
    data class NewDocument(val name: String = "") : MemberSheet
    data class Recruit(val salaryInput: String = "", val draft: MemberDraft = MemberDraft()) : MemberSheet
    data class Salary(val salaryInput: String) : MemberSheet
}

data class MemberState(
    val today: LocalDate,
    val member: TeamMember? = null,
    val tasks: List<Task> = emptyList(),
    val showDone: Boolean = false,
    val apprenticeship: Apprenticeship? = null,
    val salaries: List<SalaryPayment> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val roles: List<Role> = emptyList(),
    val collapsed: Set<String> = emptySet(),
    val sheet: MemberSheet? = null,
    val seniority: Seniority? = null,
) {
    val openTasks: List<Task> get() = tasks.filter { it.open }
    val doneTasks: List<Task> get() = tasks.filter { !it.open }
    val currentMonthPaid: Boolean get() = salaries.any { it.month == monthKey(today) }
}

/** Documents demandés par défaut à un apprenti ; le tailleur en ajoute ou en retire. */
val DefaultApprenticeDocuments = listOf(
    "Pièce d'identité ou acte de naissance",
    "Photos d'identité",
    "Contrat signé",
    "Autorisation parentale (mineur)",
    "Certificat de scolarité",
)

class MemberViewModel(
    private val memberId: String,
    private val team: TeamRepository,
    tasks: TaskRepository,
    private val apprenticeships: ApprenticeshipRepository,
    private val salaries: SalaryRepository,
    private val photos: PhotoStore,
    private val notifier: ReminderNotifier,
    private val roleRepository: RoleRepository,
    private val accessRepository: AccessRepository,
) : ViewModel() {
    private data class Ui(val showDone: Boolean = false, val collapsed: Set<String> = emptySet(), val sheet: MemberSheet? = null)

    private val ui = MutableStateFlow(Ui())

    val state: StateFlow<MemberState> = combine(
        combine(team.observeMember(memberId), roleRepository.observeRoles(), team.observeMembers(), apprenticeships.observeAll()) { m, r, all, contracts ->
            Triple(m, r, Promotions.compute(all, contracts)[memberId])
        },
        tasks.observeTasksForMember(memberId),
        apprenticeships.observe(memberId),
        salaries.observeForMember(memberId),
        ui,
    ) { (member, roleList, rank), memberTasks, contract, paid, u ->
        val day = today()
        MemberState(
            today = day,
            member = member,
            tasks = memberTasks,
            showDone = u.showDone,
            apprenticeship = contract,
            salaries = paid,
            reminders = member?.let { Reminders.compute(day, listOf(it), listOfNotNull(contract), paid) }.orEmpty(),
            collapsed = u.collapsed,
            sheet = u.sheet,
            roles = roleList,
            seniority = rank,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MemberState(today()))

    init {
        // Les rappels de cette personne passent par les notifications : on demande l'autorisation ici.
        viewModelScope.launch {
            val member = team.observeMember(memberId).filterNotNull().first()
            if (member.kind != MemberKind.Other) notifier.requestPermission()
        }
    }

    // Accès à l'app

    /** Droits de cette personne dans l'app, ou null si elle n'y a pas accès. */
    val appAccess: StateFlow<Permissions?> = team.observeMember(memberId)
        .map { it?.phoneNumber.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { phone -> if (phone.isEmpty()) flowOf(null) else accessRepository.observe(phone) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Le numéro est déjà rattaché à un autre atelier. */
    private val _phoneTaken = MutableStateFlow(false)
    val phoneTaken: StateFlow<Boolean> = _phoneTaken

    /** Ouvre l'accès : la personne se connecte avec son numéro ; rien n'est coché au départ. */
    fun openAccess() {
        val member = state.value.member ?: return
        if (member.phoneNumber.isEmpty() || !member.active) return
        viewModelScope.launch {
            val available = accessRepository.phoneAvailable(member.phoneNumber)
            _phoneTaken.value = !available
            if (available) accessRepository.grant(member, Permissions())
        }
    }

    fun toggleRight(change: (Permissions) -> Permissions) {
        val member = state.value.member ?: return
        val current = appAccess.value ?: return
        accessRepository.grant(member, change(current))
    }

    fun closeAccess() {
        state.value.member?.phoneNumber?.takeIf { it.isNotEmpty() }?.let(accessRepository::revoke)
    }

    fun toggleDone() = ui.update { it.copy(showDone = !it.showDone) }

    fun toggleSection(key: String) = ui.update {
        it.copy(collapsed = if (key in it.collapsed) it.collapsed - key else it.collapsed + key)
    }

    fun closeSheet() = ui.update { it.copy(sheet = null) }

    private fun open(sheet: MemberSheet) = ui.update { it.copy(sheet = sheet) }

    fun updateSheet(change: (MemberSheet) -> MemberSheet) = ui.update { it.copy(sheet = it.sheet?.let(change)) }

    // Fiche

    fun edit() = state.value.member?.let { open(MemberSheet.Edit(it.toDraft())) }

    fun saveEdit() {
        val draft = (ui.value.sheet as? MemberSheet.Edit)?.draft ?: return
        val member = state.value.member ?: return
        if (!draft.canSave) return
        val (role, checked) = resolveRole(draft, state.value.roles, roleRepository)
        if (role == null) {
            ui.update { it.copy(sheet = MemberSheet.Edit(checked)) }
            return
        }
        val updated = checked.toMember(member, role)
        team.saveMember(updated)
        // L'accès suit la fiche : nouveau numéro ou nouveau nom.
        appAccess.value?.let { rights ->
            if (updated.phoneNumber != member.phoneNumber) accessRepository.revoke(member.phoneNumber)
            if (updated.phoneNumber.isNotEmpty()) accessRepository.grant(updated, rights)
        }
        closeSheet()
    }

    fun askRetire() = open(MemberSheet.Retire())

    /** Retirer de l'équipe : suppression douce, l'historique reste. */
    fun retire() {
        val member = state.value.member ?: return
        val reason = (ui.value.sheet as? MemberSheet.Retire)?.reason.orEmpty()
        team.retire(member, today(), reason)
        // Retirer quelqu'un de l'équipe lui coupe aussi l'accès à l'app.
        if (appAccess.value != null) accessRepository.revoke(member.phoneNumber)
        closeSheet()
    }

    fun reinstate() {
        state.value.member?.let(team::reinstate)
    }

    // Apprentissage

    /** Crée le contrat d'un apprenti, avec la liste de documents par défaut. */
    fun createApprenticeship() {
        if (state.value.apprenticeship != null) return
        apprenticeships.save(
            Apprenticeship(
                memberId = memberId,
                signedOn = today(),
                startDate = today(),
                documents = DefaultApprenticeDocuments.map { ApprenticeDocument(Ids.newId(), it) },
            )
        )
    }

    private fun updateContract(change: (Apprenticeship) -> Apprenticeship) {
        state.value.apprenticeship?.let { apprenticeships.save(change(it)) }
    }

    fun toggleDocument(id: String) = updateContract { a ->
        a.copy(documents = a.documents.map { d -> if (d.id == id) d.copy(received = !d.received, receivedOn = if (d.received) null else today()) else d })
    }

    /** Photo d'un document, gardée sur le téléphone ; le document passe à « reçu ». */
    fun photographDocument(id: String) {
        viewModelScope.launch {
            val photo = photos.takePhoto() ?: return@launch
            updateContract { a ->
                a.copy(documents = a.documents.map { d -> if (d.id == id) d.copy(photo = photo, received = true, receivedOn = d.receivedOn ?: today()) else d })
            }
        }
    }

    fun removeDocument(id: String) = updateContract { a -> a.copy(documents = a.documents.filterNot { it.id == id }) }

    fun newDocument() = open(MemberSheet.NewDocument())

    fun saveDocument() {
        val name = (ui.value.sheet as? MemberSheet.NewDocument)?.name?.trim().orEmpty()
        if (name.isEmpty()) return
        updateContract { a -> a.copy(documents = a.documents + ApprenticeDocument(Ids.newId(), name)) }
        closeSheet()
    }

    fun setExamResult(result: ExamResult) = updateContract { it.copy(examResult = result) }

    fun newPayment() = open(MemberSheet.Payment())

    /** Versement de l'apprenti (acompte puis suivants), affecté à l'inscription d'abord. */
    fun savePayment() {
        val sheet = ui.value.sheet as? MemberSheet.Payment ?: return
        val amount = sheet.amountInput.toLongOrNull()?.takeIf { it > 0 } ?: return
        updateContract { a -> a.copy(payments = a.payments + FeePayment(Ids.newId(), amount, today(), sheet.note.trim())) }
        closeSheet()
    }

    // Collaborateur

    /** Recrutement : on choisit un rôle salarié de la liste (ou on en crée un), puis le salaire. */
    fun askRecruit() {
        val salaried = state.value.roles.firstOrNull { it.active && it.kind == MemberKind.Collaborator }
        open(
            MemberSheet.Recruit(
                draft = MemberDraft(
                    roleId = salaried?.id,
                    newRole = if (salaried == null) NewRoleDraft(kind = MemberKind.Collaborator) else null,
                ),
            )
        )
    }

    /** L'apprenti recruté devient collaborateur, payé chaque fin de mois. */
    fun recruit() {
        val member = state.value.member ?: return
        val sheet = ui.value.sheet as? MemberSheet.Recruit ?: return
        val salary = sheet.salaryInput.toLongOrNull()?.takeIf { it > 0 } ?: return
        val draft = sheet.draft.copy(newRole = sheet.draft.newRole?.copy(kind = MemberKind.Collaborator))
        val (role, checked) = resolveRole(draft, state.value.roles, roleRepository)
        if (role == null) {
            ui.update { it.copy(sheet = sheet.copy(draft = checked)) }
            return
        }
        team.saveMember(member.copy(roleId = role.id, role = role.name, kind = role.kind, monthlySalary = salary, hiredOn = today()))
        closeSheet()
    }

    fun editSalary() = state.value.member?.let { open(MemberSheet.Salary(it.monthlySalary.takeIf { s -> s > 0 }?.toString().orEmpty())) }

    fun saveSalary() {
        val member = state.value.member ?: return
        val salary = (ui.value.sheet as? MemberSheet.Salary)?.salaryInput?.toLongOrNull()?.takeIf { it > 0 } ?: return
        team.saveMember(member.copy(monthlySalary = salary))
        closeSheet()
    }

    /** Salaire du mois en cours versé. */
    fun paySalary() {
        val member = state.value.member ?: return
        if (member.monthlySalary <= 0 || state.value.currentMonthPaid) return
        salaries.save(SalaryPayment(Ids.newId(), member.id, monthKey(today()), member.monthlySalary, today()))
    }
}

// ---------------------------------------------------------------- Rôles

/** Feuille « Nouveau rôle » / « Modifier le rôle ». */
data class RoleDraft(val id: String? = null, val name: String = "", val kind: MemberKind = MemberKind.Collaborator, val similar: Role? = null)

data class RolesState(
    val roles: List<Role> = emptyList(),
    val members: List<TeamMember> = emptyList(),
    val retiredCollapsed: Boolean = true,
    val sheet: RoleDraft? = null,
) {
    val active: List<Role> get() = roles.filter { it.active }
    val retired: List<Role> get() = roles.filter { !it.active }
    fun count(role: Role): Int = members.count { it.active && it.roleId == role.id }
}

class RolesViewModel(private val roles: RoleRepository, team: TeamRepository) : ViewModel() {
    private val ui = MutableStateFlow(Pair<RoleDraft?, Boolean>(null, true))

    init {
        viewModelScope.launch { roles.ensureDefaults() }
    }

    val state: StateFlow<RolesState> = combine(roles.observeRoles(), team.observeMembers(), ui) { r, m, (sheet, collapsed) ->
        RolesState(r, m, collapsed, sheet)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RolesState())

    fun toggleRetired() = ui.update { it.copy(second = !it.second) }

    fun newRole() = ui.update { it.copy(first = RoleDraft()) }

    fun editRole(role: Role) = ui.update { it.copy(first = RoleDraft(role.id, role.name, role.kind)) }

    fun closeSheet() = ui.update { it.copy(first = null) }

    fun updateSheet(change: (RoleDraft) -> RoleDraft) = ui.update { it.copy(first = it.first?.let(change)?.copy(similar = null)) }

    fun save() {
        val draft = ui.value.first ?: return
        val name = draft.name.trim()
        if (name.isEmpty()) return
        val s = state.value
        RoleNames.findSimilar(name, s.roles, exceptId = draft.id)?.let { similar ->
            ui.update { it.copy(first = draft.copy(similar = similar)) }
            return
        }
        val existing = s.roles.firstOrNull { it.id == draft.id }
        if (existing == null) {
            roles.saveRole(Role(id = Ids.newId(), name = name, kind = draft.kind, createdAt = Ids.now()))
        } else {
            roles.updateRole(existing.copy(name = name, kind = draft.kind), s.members)
        }
        closeSheet()
    }

    /** Retirer un rôle : il ne se propose plus, mais reste sur les fiches qui l'ont. */
    fun retire(role: Role) = roles.saveRole(role.copy(active = false))

    fun reinstate(role: Role) = roles.saveRole(role.copy(active = true))
}
