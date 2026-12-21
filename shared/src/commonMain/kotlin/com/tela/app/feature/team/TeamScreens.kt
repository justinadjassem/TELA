package com.tela.app.feature.team

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Format
import com.tela.app.data.Task
import com.tela.app.data.MemberKind
import androidx.compose.foundation.layout.width
import com.tela.app.feature.order.SoftButton
import com.tela.app.feature.order.CheckCircle
import com.tela.app.data.Seniority
import com.tela.app.data.Role
import com.tela.app.data.TeamMember
import com.tela.app.feature.orders.TaskStatusLabel
import com.tela.app.resources.Res
import com.tela.app.resources.*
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
import com.tela.app.resources.team_promotion_junior
import com.tela.app.resources.team_promotion_senior
import com.tela.app.resources.access_title
import com.tela.app.resources.access_need_phone
import com.tela.app.resources.access_closed
import com.tela.app.resources.access_open
import com.tela.app.resources.access_opened
import com.tela.app.resources.access_close
import com.tela.app.resources.access_phone_taken
import com.tela.app.resources.right_clients
import com.tela.app.resources.right_measure
import com.tela.app.resources.right_orders
import com.tela.app.resources.right_tasks
import com.tela.app.resources.right_finances
import com.tela.app.resources.right_finances_hint
import com.tela.app.resources.team_role
import com.tela.app.resources.team_role_placeholder
import com.tela.app.resources.team_subtitle
import com.tela.app.resources.team_tasks_done
import com.tela.app.resources.team_tasks_none
import com.tela.app.resources.team_tasks_open
import com.tela.app.resources.team_title
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.CollapsibleHeader
import com.tela.app.ui.FilledIconButton
import com.tela.app.ui.Hairline
import com.tela.app.ui.HeaderIconButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.LinkButton
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PhoneTextField
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// ---------------------------------------------------------------- Équipe

@Composable
fun TeamScreen(viewModel: TeamViewModel, onOpen: (String) -> Unit, onRoles: () -> Unit, onBack: () -> Unit) {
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
            Spacer(Modifier.height(8.dp))
            // Liste des rôles, gérée par le tailleur.
            Row(
                Modifier.fillMaxWidth().clickable(role = SemanticsRole.Button, onClick = onRoles).padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(stringResource(Res.string.team_roles_link), modifier = Modifier.weight(1f), style = type.body15Medium.copy(color = colors.textPrimary))
                BasicText(state.roles.count { it.active }.toString(), style = type.label13.copy(color = colors.textSecondary))
                Spacer(Modifier.size(6.dp))
                TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
            }
            Hairline()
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
                        state.seniority[m.id]?.let { seniorityLabel(it) },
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
            MemberFormSheet(
                title = stringResource(Res.string.team_new_title),
                draft = draft,
                roles = state.roles,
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
private fun MemberFormSheet(
    title: String,
    draft: MemberDraft,
    roles: List<Role>,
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
            RolePicker(roles.filter { it.active || it.id == draft.roleId }, draft, onChange)
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            PrimaryButton(stringResource(Res.string.action_save), onSave, enabled = draft.canSave)
        }
    }
}

// ---------------------------------------------------------------- Fiche d'une personne

@Composable
fun MemberScreen(viewModel: MemberViewModel, onOpenOrder: (String) -> Unit, onEditContract: (memberName: String) -> Unit, onBack: () -> Unit) {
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
                state.seniority?.let { seniorityLabel(it) },
                member.phoneNumber.takeIf { it.isNotEmpty() }?.let(PhoneRules::display),
            ),
            headerAction = {
                // Appeler, modifier, retirer (ou réintégrer) : des boutons ronds à icône.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (member.phoneNumber.isNotEmpty()) {
                        HeaderIconButton(TelaIcons.Phone, stringResource(Res.string.client_call)) {
                            runCatching { uriHandler.openUri("tel:${member.phoneNumber}") }
                        }
                    }
                    HeaderIconButton(TelaIcons.Pencil, stringResource(Res.string.team_edit_icon, member.name), viewModel::edit)
                    if (member.active) {
                        HeaderIconButton(TelaIcons.PersonRemove, stringResource(Res.string.team_retire_icon, member.name), viewModel::askRetire)
                    } else {
                        HeaderIconButton(TelaIcons.PersonReturn, stringResource(Res.string.team_reinstate_icon, member.name), viewModel::reinstate)
                    }
                }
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
            // Rappels du moment (les mêmes partent en notification).
            if (state.reminders.isNotEmpty()) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.accentLight).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BasicText(stringResource(Res.string.app_alerts), style = type.label12Strong.copy(color = colors.textPrimary))
                    state.reminders.forEach { r ->
                        BasicText("${r.title} — ${r.text}", style = type.label13.copy(color = colors.textPrimary))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            when (member.kind) {
                MemberKind.Apprentice -> {
                    ApprenticeSections(state, viewModel, onEditContract = { onEditContract(member.name) })
                    Spacer(Modifier.height(24.dp))
                }
                MemberKind.Collaborator -> {
                    SalarySection(state, viewModel)
                    Spacer(Modifier.height(24.dp))
                }
                MemberKind.Other -> Unit
            }
            if (member.active) {
                AccessSection(member, collapsed = "access" in state.collapsed, viewModel)
                Spacer(Modifier.height(24.dp))
            }
            // « Ses tâches » : toutes commandes confondues, par échéance.
            CollapsibleHeader(stringResource(Res.string.team_tasks_open), "tasks" in state.collapsed, { viewModel.toggleSection("tasks") }) {
                BasicText(state.openTasks.size.toString(), style = type.label13.copy(color = colors.textSecondary))
            }
            if ("tasks" !in state.collapsed) {
                if (state.openTasks.isEmpty()) {
                    BasicText(stringResource(Res.string.team_tasks_none), modifier = Modifier.padding(vertical = 10.dp), style = type.body15.copy(color = colors.textSecondary))
                }
                state.openTasks.forEach { TaskLine(it, state.today, onClick = { onOpenOrder(it.orderId) }) }
            }
            if (state.doneTasks.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                CollapsibleHeader(stringResource(Res.string.team_tasks_done), !state.showDone, viewModel::toggleDone) {
                    BasicText(state.doneTasks.size.toString(), style = type.label13.copy(color = colors.textSecondary))
                }
                if (state.showDone) state.doneTasks.forEach { TaskLine(it, state.today, onClick = { onOpenOrder(it.orderId) }) }
            }
        }
        state.sheet?.let { sheet -> MemberSheets(sheet, member, state.roles, viewModel) }
    }
}

/** Accès à l'app : ouvert par le patron, droit par droit. */
@Composable
private fun AccessSection(member: TeamMember, collapsed: Boolean, viewModel: MemberViewModel) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val rights by viewModel.appAccess.collectAsStateWithLifecycle()
    val taken by viewModel.phoneTaken.collectAsStateWithLifecycle()
    CollapsibleHeader(stringResource(Res.string.access_title), collapsed, { viewModel.toggleSection("access") }) {}
    if (collapsed) return
    val phone = member.phoneNumber.takeIf { it.isNotEmpty() }?.let(PhoneRules::display)
    val current = rights
    when {
        phone == null -> BasicText(stringResource(Res.string.access_need_phone), modifier = Modifier.padding(vertical = 10.dp), style = type.body15.copy(color = colors.textSecondary))
        current == null -> {
            BasicText(stringResource(Res.string.access_closed, phone), modifier = Modifier.padding(vertical = 10.dp), style = type.body15.copy(color = colors.textSecondary))
            if (taken) BasicText(stringResource(Res.string.access_phone_taken), modifier = Modifier.padding(bottom = 10.dp), style = type.body15Medium.copy(color = colors.textAccent))
            SoftButton(stringResource(Res.string.access_open), viewModel::openAccess)
        }
        else -> {
            BasicText(stringResource(Res.string.access_opened, phone), modifier = Modifier.padding(vertical = 10.dp), style = type.body15.copy(color = colors.textSecondary))
            RightRow(stringResource(Res.string.right_clients), current.clients) { viewModel.toggleRight { it.copy(clients = !it.clients) } }
            RightRow(stringResource(Res.string.right_measure), current.measure) { viewModel.toggleRight { it.copy(measure = !it.measure) } }
            RightRow(stringResource(Res.string.right_orders), current.orders) { viewModel.toggleRight { it.copy(orders = !it.orders) } }
            RightRow(stringResource(Res.string.right_tasks), current.tasks) { viewModel.toggleRight { it.copy(tasks = !it.tasks) } }
            RightRow(stringResource(Res.string.right_finances), current.finances, stringResource(Res.string.right_finances_hint)) {
                viewModel.toggleRight { it.copy(finances = !it.finances) }
            }
            Spacer(Modifier.height(8.dp))
            LinkButton(stringResource(Res.string.access_close), viewModel::closeAccess)
        }
    }
}

@Composable
private fun RightRow(label: String, checked: Boolean, hint: String? = null, onToggle: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onToggle)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(label, style = type.body15Medium.copy(color = colors.textPrimary))
                if (hint != null) BasicText(hint, style = type.label13.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.width(12.dp))
            CheckCircle(checked)
        }
        Hairline()
    }
}

/** « Senior de la promotion 2026 », ou « Junior de la promotion 2026 ». */
@Composable
internal fun seniorityLabel(seniority: Seniority): String =
    stringResource(if (seniority.isSenior) Res.string.team_promotion_senior else Res.string.team_promotion_junior, seniority.year)

internal fun MemberKind.label(): StringResource = when (this) {
    MemberKind.Apprentice -> Res.string.roles_kind_apprentice
    MemberKind.Collaborator -> Res.string.roles_kind_salaried
    MemberKind.Other -> Res.string.roles_kind_other
}

internal fun MemberKind.hint(): StringResource = when (this) {
    MemberKind.Apprentice -> Res.string.roles_kind_hint_apprentice
    MemberKind.Collaborator -> Res.string.roles_kind_hint_salaried
    MemberKind.Other -> Res.string.roles_kind_hint_other
}

/**
 * Choix du rôle en puces, parmi la liste de l'atelier, et « + Nouveau rôle » pour en créer un
 * sans quitter la feuille. Un nom trop proche d'un rôle existant est signalé, avec ce rôle à la place.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RolePicker(
    roles: List<Role>,
    draft: MemberDraft,
    onChange: ((MemberDraft) -> MemberDraft) -> Unit,
    fixedKind: MemberKind? = null,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        roles.forEach { role ->
            ChoiceChip(role.name, draft.newRole == null && draft.roleId == role.id, { onChange { it.copy(roleId = role.id, newRole = null) } })
        }
        ChoiceChip("+ " + stringResource(Res.string.roles_new_inline), draft.newRole != null, {
            onChange { it.copy(newRole = it.newRole ?: NewRoleDraft(kind = fixedKind ?: MemberKind.Collaborator)) }
        })
    }
    val newRole = draft.newRole ?: return
    Spacer(Modifier.height(12.dp))
    LineTextField(
        value = newRole.name,
        onValueChange = { v -> onChange { it.copy(newRole = newRole.copy(name = v.take(40), similar = null)) } },
        placeholder = stringResource(Res.string.roles_name_placeholder),
        textStyle = type.body17Medium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
    )
    if (fixedKind == null) {
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MemberKind.entries.forEach { k ->
                ChoiceChip(stringResource(k.label()), newRole.kind == k, { onChange { it.copy(newRole = newRole.copy(kind = k)) } })
            }
        }
        BasicText(stringResource(newRole.kind.hint()), modifier = Modifier.padding(top = 6.dp), style = type.label13.copy(color = colors.textSecondary))
    }
    newRole.similar?.let { similar ->
        BasicText(stringResource(Res.string.roles_similar, similar.name), modifier = Modifier.padding(top = 10.dp), style = type.label13.copy(color = colors.textAccent))
        LinkButton(stringResource(Res.string.roles_use_similar, similar.name), { onChange { it.copy(roleId = similar.id, newRole = null) } })
    }
}

/** Les feuilles de la fiche : modifier, retirer, versement, document, recrutement, salaire. */
@Composable
private fun MemberSheets(sheet: MemberSheet, member: TeamMember, roles: List<Role>, viewModel: MemberViewModel) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    when (sheet) {
        is MemberSheet.Edit -> MemberFormSheet(
            title = stringResource(Res.string.team_edit_title),
            draft = sheet.draft,
            roles = roles,
            onChange = { change -> viewModel.updateSheet { (it as MemberSheet.Edit).copy(draft = change(it.draft)) } },
            onSave = viewModel::saveEdit,
            onDismiss = viewModel::closeSheet,
        )
        is MemberSheet.Retire -> BottomSheet(stringResource(Res.string.team_retire_title, member.name), onDismiss = viewModel::closeSheet) {
            BasicText(stringResource(Res.string.team_retire_body), style = type.body15.copy(color = colors.textSecondary))
            Spacer(Modifier.height(16.dp))
            LabeledField(stringResource(Res.string.team_retire_reason)) {
                LineTextField(
                    value = sheet.reason,
                    onValueChange = { v -> viewModel.updateSheet { MemberSheet.Retire(v.take(120)) } },
                    placeholder = stringResource(Res.string.team_retire_reason_placeholder),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                )
            }
            SheetActions(stringResource(Res.string.team_retire), viewModel::retire, viewModel::closeSheet)
        }
        is MemberSheet.Payment -> BottomSheet(stringResource(Res.string.app_payment_title), onDismiss = viewModel::closeSheet) {
            AmountField(stringResource(Res.string.app_payment_amount), sheet.amountInput) { v -> viewModel.updateSheet { (it as MemberSheet.Payment).copy(amountInput = v) } }
            Spacer(Modifier.height(16.dp))
            LabeledField(stringResource(Res.string.app_payment_note)) {
                LineTextField(
                    value = sheet.note,
                    onValueChange = { v -> viewModel.updateSheet { (it as MemberSheet.Payment).copy(note = v.take(60)) } },
                    placeholder = stringResource(Res.string.app_payment_note_placeholder),
                    textStyle = type.body15,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                )
            }
            SheetActions(stringResource(Res.string.action_save), viewModel::savePayment, viewModel::closeSheet, enabled = (sheet.amountInput.toLongOrNull() ?: 0) > 0)
        }
        is MemberSheet.NewDocument -> BottomSheet(stringResource(Res.string.app_document_title), onDismiss = viewModel::closeSheet) {
            LabeledField(stringResource(Res.string.app_document_name)) {
                LineTextField(
                    value = sheet.name,
                    onValueChange = { v -> viewModel.updateSheet { MemberSheet.NewDocument(v.take(60)) } },
                    placeholder = stringResource(Res.string.app_document_placeholder),
                    textStyle = type.body15,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                )
            }
            SheetActions(stringResource(Res.string.action_save), viewModel::saveDocument, viewModel::closeSheet, enabled = sheet.name.isNotBlank())
        }
        is MemberSheet.Recruit -> BottomSheet(stringResource(Res.string.app_recruit_title, member.name), onDismiss = viewModel::closeSheet) {
            BasicText(stringResource(Res.string.app_recruit_body, member.name), style = type.body15.copy(color = colors.textSecondary))
            Spacer(Modifier.height(16.dp))
            LabeledField(stringResource(Res.string.app_recruit_role)) {
                RolePicker(
                    roles.filter { it.active && it.kind == MemberKind.Collaborator },
                    sheet.draft,
                    onChange = { change -> viewModel.updateSheet { (it as MemberSheet.Recruit).copy(draft = change(it.draft)) } },
                    fixedKind = MemberKind.Collaborator,
                )
            }
            Spacer(Modifier.height(16.dp))
            AmountField(stringResource(Res.string.app_salary_amount), sheet.salaryInput) { v -> viewModel.updateSheet { (it as MemberSheet.Recruit).copy(salaryInput = v) } }
            SheetActions(
                stringResource(Res.string.app_recruit), viewModel::recruit, viewModel::closeSheet,
                enabled = (sheet.salaryInput.toLongOrNull() ?: 0) > 0 && (sheet.draft.roleId != null || sheet.draft.newRole?.name?.isNotBlank() == true),
            )
        }
        is MemberSheet.Salary -> BottomSheet(stringResource(Res.string.app_salary_edit), onDismiss = viewModel::closeSheet) {
            AmountField(stringResource(Res.string.app_salary_amount), sheet.salaryInput) { v -> viewModel.updateSheet { MemberSheet.Salary(v) } }
            SheetActions(stringResource(Res.string.action_save), viewModel::saveSalary, viewModel::closeSheet, enabled = (sheet.salaryInput.toLongOrNull() ?: 0) > 0)
        }
    }
}

@Composable
private fun AmountField(label: String, value: String, onChange: (String) -> Unit) {
    LabeledField(label) {
        LineTextField(
            value = value,
            onValueChange = { onChange(it.filter(Char::isDigit).take(9)) },
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        )
    }
}

@Composable
private fun SheetActions(label: String, onConfirm: () -> Unit, onCancel: () -> Unit, enabled: Boolean = true) {
    Spacer(Modifier.height(24.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        LinkButton(stringResource(Res.string.action_cancel), onCancel)
        PrimaryButton(label, onConfirm, enabled = enabled)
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

// ---------------------------------------------------------------- Rôles

@Composable
fun RolesScreen(viewModel: RolesViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = stringResource(Res.string.roles_title),
            onBack = onBack,
            headerAction = { FilledIconButton(TelaIcons.Plus, stringResource(Res.string.roles_add), viewModel::newRole) },
        ) {
            BasicText(stringResource(Res.string.roles_subtitle), style = type.body15.copy(color = colors.textSecondary))
            Spacer(Modifier.height(12.dp))
            state.active.forEach { role -> RoleRow(role, state.count(role), onEdit = { viewModel.editRole(role) }, onRetire = { viewModel.retire(role) }) }
            if (state.retired.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                CollapsibleHeader(stringResource(Res.string.roles_retired), state.retiredCollapsed, viewModel::toggleRetired) {
                    BasicText(state.retired.size.toString(), style = type.label13.copy(color = colors.textSecondary))
                }
                if (!state.retiredCollapsed) {
                    state.retired.forEach { role -> RoleRow(role, state.count(role), onEdit = { viewModel.editRole(role) }, onReinstate = { viewModel.reinstate(role) }) }
                }
            }
        }
        state.sheet?.let { draft ->
            BottomSheet(stringResource(if (draft.id == null) Res.string.roles_add else Res.string.roles_edit), onDismiss = viewModel::closeSheet) {
                LabeledField(stringResource(Res.string.roles_name)) {
                    LineTextField(
                        value = draft.name,
                        onValueChange = { v -> viewModel.updateSheet { it.copy(name = v.take(40)) } },
                        placeholder = stringResource(Res.string.roles_name_placeholder),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    )
                }
                draft.similar?.let {
                    BasicText(stringResource(Res.string.roles_similar, it.name), modifier = Modifier.padding(top = 10.dp), style = type.label13.copy(color = colors.textAccent))
                }
                Spacer(Modifier.height(20.dp))
                LabeledField(stringResource(Res.string.roles_kind_label)) {
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MemberKind.entries.forEach { k -> ChoiceChip(stringResource(k.label()), draft.kind == k, { viewModel.updateSheet { it.copy(kind = k) } }) }
                    }
                }
                BasicText(stringResource(draft.kind.hint()), modifier = Modifier.padding(top = 6.dp), style = type.label13.copy(color = colors.textSecondary))
                SheetActions(stringResource(Res.string.action_save), viewModel::save, viewModel::closeSheet, enabled = draft.name.isNotBlank())
            }
        }
    }
}

@Composable
private fun RoleRow(role: Role, count: Int, onEdit: () -> Unit, onRetire: (() -> Unit)? = null, onReinstate: (() -> Unit)? = null) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(role.name, style = type.body17Medium.copy(color = if (role.active) colors.textPrimary else colors.textSecondary))
                BasicText(
                    listOf(stringResource(role.kind.label()), pluralStringResource(Res.plurals.roles_count, count, count)).joinToString(" · "),
                    style = type.label13.copy(color = colors.textSecondary),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderIconButton(TelaIcons.Pencil, stringResource(Res.string.roles_edit), onEdit)
                onRetire?.let { HeaderIconButton(TelaIcons.Minus, stringResource(Res.string.roles_retire, role.name), it) }
                onReinstate?.let { HeaderIconButton(TelaIcons.PersonReturn, stringResource(Res.string.roles_reinstate, role.name), it) }
            }
        }
        Hairline()
    }
}
