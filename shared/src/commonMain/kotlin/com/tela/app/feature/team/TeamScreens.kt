package com.tela.app.feature.team

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Format
import com.tela.app.data.Task
import com.tela.app.data.TeamMember
import com.tela.app.feature.orders.TaskStatusLabel
import com.tela.app.resources.Res
import com.tela.app.resources.action_cancel
import com.tela.app.resources.action_save
import com.tela.app.resources.client_call
import com.tela.app.resources.details_name_label
import com.tela.app.resources.details_phone_placeholder
import com.tela.app.resources.new_client_phone_label
import com.tela.app.resources.tasks_due
import com.tela.app.resources.tasks_late
import com.tela.app.resources.team_add
import com.tela.app.resources.team_edit
import com.tela.app.resources.team_edit_title
import com.tela.app.resources.team_empty
import com.tela.app.resources.team_former
import com.tela.app.resources.team_former_badge
import com.tela.app.resources.team_former_since
import com.tela.app.resources.team_name_placeholder
import com.tela.app.resources.team_new_title
import com.tela.app.resources.team_open_count
import com.tela.app.resources.team_reinstate
import com.tela.app.resources.team_retire
import com.tela.app.resources.team_retire_body
import com.tela.app.resources.team_retire_reason
import com.tela.app.resources.team_retire_reason_placeholder
import com.tela.app.resources.team_retire_title
import com.tela.app.resources.team_role
import com.tela.app.resources.team_role_placeholder
import com.tela.app.resources.team_subtitle
import com.tela.app.resources.team_tasks_done
import com.tela.app.resources.team_tasks_none
import com.tela.app.resources.team_tasks_open
import com.tela.app.resources.team_title
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.CollapsibleHeader
import com.tela.app.ui.FilledIconButton
import com.tela.app.ui.Hairline
import com.tela.app.ui.HeaderIconButton
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.LinkButton
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PhoneTextField
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcons
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// ---------------------------------------------------------------- Équipe

@Composable
fun TeamScreen(viewModel: TeamViewModel, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = stringResource(Res.string.team_title),
            onBack = onBack,
            headerAction = { FilledIconButton(TelaIcons.Plus, stringResource(Res.string.team_add), viewModel::newMember) },
        ) {
            BasicText(stringResource(Res.string.team_subtitle), style = type.body15.copy(color = colors.textSecondary))
            Spacer(Modifier.height(12.dp))
            if (state.members != null && state.active.isEmpty()) {
                BasicText(stringResource(Res.string.team_empty), modifier = Modifier.padding(vertical = 12.dp), style = type.body15.copy(color = colors.textSecondary))
            }
            state.active.forEach { m ->
                val open = state.openTasks[m.id] ?: 0
                PersonRow(
                    m,
                    detail = listOfNotNull(
                        m.role.ifBlank { null },
                        if (open > 0) pluralStringResource(Res.plurals.team_open_count, open, open) else null,
                    ).joinToString(" · "),
                    onClick = { onOpen(m.id) },
                )
            }
            // Anciens membres : gardés pour l'historique, repliés par défaut.
            if (state.former.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                CollapsibleHeader(stringResource(Res.string.team_former), state.formerCollapsed, viewModel::toggleFormer) {
                    BasicText(state.former.size.toString(), style = type.label13.copy(color = colors.textSecondary))
                }
                if (!state.formerCollapsed) {
                    state.former.forEach { m ->
                        PersonRow(
                            m,
                            detail = listOfNotNull(m.role.ifBlank { null }, m.leftOn?.let { stringResource(Res.string.team_former_since, Format.shortDate(it)) }).joinToString(" · "),
                            onClick = { onOpen(m.id) },
                            dimmed = true,
                        )
                    }
                }
            }
        }
        state.sheet?.let { draft ->
            MemberSheet(
                title = stringResource(Res.string.team_new_title),
                draft = draft,
                onChange = viewModel::updateSheet,
                onSave = viewModel::save,
                onDismiss = viewModel::closeSheet,
            )
        }
    }
}

@Composable
private fun PersonRow(member: TeamMember, detail: String, onClick: () -> Unit, dimmed: Boolean = false) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(vertical = 12.dp)) {
            BasicText(member.name, style = type.body17Medium.copy(color = if (dimmed) colors.textSecondary else colors.textPrimary))
            if (detail.isNotEmpty()) BasicText(detail, style = type.body15.copy(color = colors.textSecondary))
        }
        Hairline()
    }
}

/** Feuille « Nouvelle personne » / « Modifier la personne ». */
@Composable
private fun MemberSheet(
    title: String,
    draft: MemberDraft,
    onChange: ((MemberDraft) -> MemberDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    BottomSheet(title, onDismiss = onDismiss) {
        LabeledField(stringResource(Res.string.details_name_label)) {
            LineTextField(
                value = draft.name,
                onValueChange = { v -> onChange { it.copy(name = v.take(60)) } },
                placeholder = stringResource(Res.string.team_name_placeholder),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            )
        }
        Spacer(Modifier.height(20.dp))
        LabeledField(stringResource(Res.string.new_client_phone_label)) {
            PhoneTextField(draft.phoneDigits, { v -> onChange { it.copy(phoneDigits = v) } }, stringResource(Res.string.details_phone_placeholder), imeAction = ImeAction.Next)
        }
        Spacer(Modifier.height(20.dp))
        LabeledField(stringResource(Res.string.team_role)) {
            LineTextField(
                value = draft.role,
                onValueChange = { v -> onChange { it.copy(role = v.take(40)) } },
                placeholder = stringResource(Res.string.team_role_placeholder),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            PrimaryButton(stringResource(Res.string.action_save), onSave, enabled = draft.canSave)
        }
    }
}

// ---------------------------------------------------------------- Fiche d'une personne

@Composable
fun MemberScreen(viewModel: MemberViewModel, onOpenOrder: (String) -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val member = state.member ?: return
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val uriHandler = LocalUriHandler.current
    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = member.name,
            onBack = onBack,
            breadcrumb = listOfNotNull(
                member.role.ifBlank { null },
                member.phoneNumber.takeIf { it.isNotEmpty() }?.let(PhoneRules::display),
            ),
            headerAction = member.phoneNumber.takeIf { it.isNotEmpty() }?.let { phone ->
                { HeaderIconButton(TelaIcons.Phone, stringResource(Res.string.client_call)) { runCatching { uriHandler.openUri("tel:$phone") } } }
            },
        ) {
            if (!member.active) {
                BasicText(
                    listOfNotNull(
                        stringResource(Res.string.team_former_badge, member.leftOn?.let(Format::shortDate).orEmpty()),
                        member.leftReason.ifBlank { null },
                    ).joinToString(" · "),
                    style = type.body15.copy(color = colors.textAccent),
                )
                Spacer(Modifier.height(12.dp))
            }
            // « Ses tâches » : toutes commandes confondues, par échéance.
            BasicText(stringResource(Res.string.team_tasks_open), style = type.label13.copy(color = colors.textSecondary))
            if (state.openTasks.isEmpty()) {
                BasicText(stringResource(Res.string.team_tasks_none), modifier = Modifier.padding(vertical = 10.dp), style = type.body15.copy(color = colors.textSecondary))
            }
            state.openTasks.forEach { TaskLine(it, state.today, onClick = { onOpenOrder(it.orderId) }) }
            if (state.doneTasks.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                CollapsibleHeader(stringResource(Res.string.team_tasks_done), !state.showDone, viewModel::toggleDone) {
                    BasicText(state.doneTasks.size.toString(), style = type.label13.copy(color = colors.textSecondary))
                }
                if (state.showDone) state.doneTasks.forEach { TaskLine(it, state.today, onClick = { onOpenOrder(it.orderId) }) }
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LinkButton(stringResource(Res.string.team_edit), viewModel::edit)
                if (member.active) {
                    LinkButton(stringResource(Res.string.team_retire), viewModel::askRetire)
                } else {
                    LinkButton(stringResource(Res.string.team_reinstate), viewModel::reinstate)
                }
            }
        }
        state.editSheet?.let { draft ->
            MemberSheet(stringResource(Res.string.team_edit_title), draft, viewModel::updateEdit, viewModel::saveEdit, viewModel::closeEdit)
        }
        state.retireReason?.let { reason ->
            BottomSheet(stringResource(Res.string.team_retire_title, member.name), onDismiss = viewModel::cancelRetire) {
                BasicText(stringResource(Res.string.team_retire_body), style = type.body15.copy(color = colors.textSecondary))
                Spacer(Modifier.height(16.dp))
                LabeledField(stringResource(Res.string.team_retire_reason)) {
                    LineTextField(
                        value = reason,
                        onValueChange = viewModel::onRetireReason,
                        placeholder = stringResource(Res.string.team_retire_reason_placeholder),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    )
                }
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LinkButton(stringResource(Res.string.action_cancel), viewModel::cancelRetire)
                    PrimaryButton(stringResource(Res.string.team_retire), viewModel::retire)
                }
            }
        }
    }
}

/** « Couture · Kaftan en lainage vert · Ayélé Kodjo · pour le 28 déc. » */
@Composable
private fun TaskLine(task: Task, today: kotlinx.datetime.LocalDate, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(task.title, style = type.body15Medium.copy(color = colors.textPrimary))
                val due = task.dueDate
                val detail = buildList {
                    add("${task.orderTitle} · ${task.clientName}")
                    if (due != null) add(stringResource(Res.string.tasks_due, Format.shortDayDate(due)))
                    if (due != null && due < today && !task.status.closed) add(stringResource(Res.string.tasks_late))
                }.joinToString(" · ")
                BasicText(detail, style = type.label13.copy(color = colors.textSecondary))
            }
            TaskStatusLabel(task.status)
        }
        Hairline()
    }
}
