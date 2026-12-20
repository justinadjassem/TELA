package com.tela.app.feature.team

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Task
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

/** Fiche « Ajouter / modifier une personne ». */
data class MemberDraft(
    val id: String? = null,
    val name: String = "",
    val phoneDigits: String = "",
    val role: String = "",
) {
    val canSave: Boolean
        get() = name.isNotBlank() && (phoneDigits.isEmpty() || phoneDigits.length == PhoneRules.NATIONAL_LENGTH)
}

internal fun MemberDraft.toMember(existing: TeamMember?): TeamMember = (existing ?: TeamMember(id = Ids.newId(), name = "", createdAt = Ids.now())).copy(
    name = name.trim(),
    phoneNumber = if (phoneDigits.isEmpty()) "" else PhoneRules.international(phoneDigits),
    role = role.trim(),
)

internal fun TeamMember.toDraft() = MemberDraft(id, name, PhoneRules.nationalDigits(phoneNumber), role)

// ---------------------------------------------------------------- Équipe

data class TeamState(
    val members: List<TeamMember>? = null,
    val openTasks: Map<String, Int> = emptyMap(),
    val formerCollapsed: Boolean = true,
    val sheet: MemberDraft? = null,
) {
    val active: List<TeamMember> get() = members.orEmpty().filter { it.active }
    val former: List<TeamMember> get() = members.orEmpty().filter { !it.active }
}

class TeamViewModel(private val team: TeamRepository, tasks: TaskRepository) : ViewModel() {
    private val ui = MutableStateFlow(Pair<MemberDraft?, Boolean>(null, true))

    val state: StateFlow<TeamState> = combine(team.observeMembers(), tasks.observeAllTasks(), ui) { members, all, (sheet, collapsed) ->
        TeamState(
            members = members,
            openTasks = all.filter { it.open && it.assigneeId != null }.groupingBy { it.assigneeId!! }.eachCount(),
            formerCollapsed = collapsed,
            sheet = sheet,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TeamState())

    fun toggleFormer() = ui.update { it.copy(second = !it.second) }

    fun newMember() = ui.update { it.copy(first = MemberDraft()) }

    fun closeSheet() = ui.update { it.copy(first = null) }

    fun updateSheet(change: (MemberDraft) -> MemberDraft) = ui.update { it.copy(first = it.first?.let(change)) }

    fun save() {
        val draft = ui.value.first ?: return
        if (!draft.canSave) return
        team.saveMember(draft.toMember(null))
        closeSheet()
    }
}

// ---------------------------------------------------------------- Fiche d'une personne et « ses tâches »

data class MemberState(
    val today: LocalDate,
    val member: TeamMember? = null,
    val tasks: List<Task> = emptyList(),
    val showDone: Boolean = false,
    val editSheet: MemberDraft? = null,
    /** Motif saisi dans la feuille « Retirer de l'équipe » ; null si la feuille est fermée. */
    val retireReason: String? = null,
) {
    val openTasks: List<Task> get() = tasks.filter { it.open }
    val doneTasks: List<Task> get() = tasks.filter { !it.open }
}

class MemberViewModel(memberId: String, private val team: TeamRepository, tasks: TaskRepository) : ViewModel() {
    private data class Ui(val showDone: Boolean = false, val edit: MemberDraft? = null, val retire: String? = null)

    private val ui = MutableStateFlow(Ui())

    val state: StateFlow<MemberState> = combine(team.observeMember(memberId), tasks.observeTasksForMember(memberId), ui) { member, memberTasks, u ->
        MemberState(today(), member, memberTasks, u.showDone, u.edit, u.retire)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MemberState(today()))

    fun toggleDone() = ui.update { it.copy(showDone = !it.showDone) }

    fun edit() = ui.update { it.copy(edit = state.value.member?.toDraft()) }

    fun closeEdit() = ui.update { it.copy(edit = null) }

    fun updateEdit(change: (MemberDraft) -> MemberDraft) = ui.update { it.copy(edit = it.edit?.let(change)) }

    fun saveEdit() {
        val draft = ui.value.edit ?: return
        val member = state.value.member ?: return
        if (!draft.canSave) return
        team.saveMember(draft.toMember(member))
        closeEdit()
    }

    fun askRetire() = ui.update { it.copy(retire = "") }

    fun onRetireReason(value: String) = ui.update { it.copy(retire = value.take(120)) }

    fun cancelRetire() = ui.update { it.copy(retire = null) }

    /** Retirer de l'équipe : suppression douce, l'historique reste. */
    fun retire() {
        val member = state.value.member ?: return
        team.retire(member, today(), ui.value.retire.orEmpty())
        cancelRetire()
    }

    fun reinstate() {
        state.value.member?.let(team::reinstate)
    }
}
