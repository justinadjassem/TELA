package com.tela.app.feature.group

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.data.Client
import com.tela.app.data.Format
import com.tela.app.data.MemberStatus
import com.tela.app.data.memberStatus
import com.tela.app.feature.order.CheckCircle
import com.tela.app.feature.orders.CollectSheet
import com.tela.app.feature.orders.PaymentLines
import com.tela.app.feature.order.PaymentScreen
import com.tela.app.feature.order.SearchPill
import com.tela.app.resources.Res
import com.tela.app.resources.group_add_member
import com.tela.app.resources.group_delivery
import com.tela.app.resources.group_delivery_none
import com.tela.app.resources.group_delivery_remove
import com.tela.app.resources.group_delivery_title
import com.tela.app.resources.group_member_measured
import com.tela.app.resources.group_member_validated
import com.tela.app.resources.group_member_waiting
import com.tela.app.resources.group_name_placeholder
import com.tela.app.resources.group_name_tip
import com.tela.app.resources.group_name_title
import com.tela.app.resources.group_no_members
import com.tela.app.resources.group_paid_summary
import com.tela.app.resources.group_payer_measured
import com.tela.app.resources.group_payer_new
import com.tela.app.resources.group_payer_no_measures
import com.tela.app.resources.group_payer_title
import com.tela.app.resources.group_payment
import com.tela.app.resources.group_pays
import com.tela.app.resources.group_progress
import com.tela.app.resources.group_sheet_add
import com.tela.app.resources.group_sheet_create
import com.tela.app.resources.group_sheet_role
import com.tela.app.resources.group_sheet_role_placeholder
import com.tela.app.resources.group_sheet_search
import com.tela.app.resources.group_sheet_template
import com.tela.app.resources.group_sheet_title
import com.tela.app.resources.group_step_count
import com.tela.app.resources.group_step_members
import com.tela.app.resources.group_step_name
import com.tela.app.resources.group_step_payer
import com.tela.app.resources.group_validate
import com.tela.app.resources.action_ok
import com.tela.app.resources.collect_action
import com.tela.app.resources.order_client_search
import com.tela.app.resources.order_header
import com.tela.app.resources.order_next
import com.tela.app.theme.TelaTheme
import com.tela.app.data.Session
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.DateWheel
import com.tela.app.ui.Dot
import com.tela.app.ui.Hairline
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.LinkButton
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.TipCard
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun groupCrumb(stepName: StringResource, step: Int) =
    listOf(stringResource(stepName), stringResource(Res.string.group_step_count, step.toString().padStart(2, '0')))

// ---------------------------------------------------------------- 15 Nom du groupe (01/03)

@Composable
fun GroupNameScreen(state: NewGroupState, onName: (String) -> Unit, onNext: () -> Unit, onBack: () -> Unit) {
    val colors = TelaTheme.colors
    val style = TelaTheme.typography.title30
    PageScaffold(
        title = stringResource(Res.string.group_name_title),
        onBack = onBack,
        headerTitle = stringResource(Res.string.order_header),
        breadcrumb = groupCrumb(Res.string.group_step_name, 1),
        bottomAction = { PrimaryButton(stringResource(Res.string.order_next), onNext, enabled = state.name.isNotBlank()) },
    ) {
        BasicTextField(
            value = state.name,
            onValueChange = onName,
            textStyle = style.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            decorationBox = { inner ->
                Box {
                    if (state.name.isEmpty()) BasicText(stringResource(Res.string.group_name_placeholder), style = style.copy(color = colors.track))
                    inner()
                }
            },
        )
        Spacer(Modifier.height(24.dp))
        TipCard(stringResource(Res.string.group_name_tip))
    }
}

// ---------------------------------------------------------------- 16 Responsable (02/03)

@Composable
fun GroupPayerScreen(
    state: NewGroupState,
    onQuery: (String) -> Unit,
    onSelect: (String) -> Unit,
    onNewClient: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    PageScaffold(
        title = stringResource(Res.string.group_payer_title),
        onBack = onBack,
        headerTitle = stringResource(Res.string.order_header),
        breadcrumb = groupCrumb(Res.string.group_step_payer, 2),
        bottomAction = { PrimaryButton(stringResource(Res.string.order_next), onNext, enabled = state.payerId != null) },
    ) {
        SearchPill(state.query, onQuery, stringResource(Res.string.order_client_search))
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.payerChoices.forEach { client ->
                PersonCard(
                    client = client,
                    subtitle = client.measurementsUpdatedOn?.let { stringResource(Res.string.group_payer_measured, Format.shortDate(it)) }
                        ?: stringResource(Res.string.group_payer_no_measures),
                    selected = client.id == state.payerId,
                    onClick = { onSelect(client.id) },
                )
            }
            NewClientCard(onNewClient)
        }
    }
}

/** Initiales d'un nom : « Thomas Lassey » → « TL ». */
internal fun initials(name: String): String =
    name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

@Composable
internal fun Avatar(name: String) {
    val colors = TelaTheme.colors
    Box(Modifier.size(44.dp).clip(CircleShape).background(colors.surface), contentAlignment = Alignment.Center) {
        BasicText(initials(name), style = TelaTheme.typography.body15Medium.copy(color = colors.textPrimary))
    }
}

@Composable
private fun PersonCard(client: Client, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.surface else colors.soft)
            .then(if (selected) Modifier.border(1.5.dp, colors.borderStrong, shape) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.clip(CircleShape).background(if (selected) colors.soft else colors.surface)) { Avatar(client.name) }
        Column(Modifier.weight(1f)) {
            BasicText(client.name, style = type.body15Medium.copy(color = colors.textPrimary))
            BasicText(subtitle, style = type.label13.copy(color = colors.textSecondary))
        }
        CheckCircle(selected)
    }
}

@Composable
private fun NewClientCard(onClick: () -> Unit) {
    val colors = TelaTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.soft)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(colors.surface), contentAlignment = Alignment.Center) {
            TelaIcon(TelaIcons.Plus, colors.textPrimary)
        }
        BasicText(stringResource(Res.string.group_payer_new), style = TelaTheme.typography.body15Medium.copy(color = colors.textPrimary))
    }
}

// ---------------------------------------------------------------- 17 Membres (03/03) et 18 Ajouter un membre

@Composable
fun GroupScreen(
    viewModel: GroupViewModel,
    onOpenMember: (orderId: String) -> Unit,
    onValidate: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val group = state.group ?: return
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = group.name,
            onBack = onBack,
            headerTitle = stringResource(Res.string.order_header),
            breadcrumb = groupCrumb(Res.string.group_step_members, 3),
            // Ajouter des membres : droit sur les commandes ; prix du groupe : droit « finances ».
            bottomAction = if (!Session.permissions.orders) null else { {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.height(48.dp).clip(CircleShape).background(colors.neutral)
                            .clickable(role = Role.Button, onClick = viewModel::openSheet).padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TelaIcon(TelaIcons.Plus, colors.textPrimary)
                        BasicText(stringResource(Res.string.group_add_member), style = type.body15Medium.copy(color = colors.textPrimary))
                    }
                    if (Session.finances) PrimaryButton(stringResource(if (group.confirmed) Res.string.group_payment else Res.string.group_validate), onValidate)
                }
            } },
        ) {
            // « Thomas Lassey paie · livraison jeu. 22 oct. » : la date se choisit en touchant la ligne.
            val parts = buildList {
                state.payer?.let { add(stringResource(Res.string.group_pays, it.name)) }
                add(
                    group.deliveryDate?.let { stringResource(Res.string.group_delivery, Format.shortDayDate(it)) }
                        ?: stringResource(Res.string.group_delivery_none)
                )
                if (group.confirmed && Session.finances) add(stringResource(Res.string.group_paid_summary, Format.amount(group.price), Format.amount(group.remainingToPay)))
            }
            BasicText(
                parts.joinToString(" · "),
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = viewModel::openDelivery),
                style = type.body15.copy(color = colors.textSecondary),
            )
            // Encaissement du reste dû par le responsable.
            if (group.confirmed && group.remainingToPay > 0) {
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.height(40.dp).clip(CircleShape).background(colors.neutral)
                        .clickable(role = Role.Button, onClick = viewModel::openCollect).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(stringResource(Res.string.collect_action), style = type.body15Medium.copy(color = colors.textPrimary))
                }
            }
            if (group.payments.isNotEmpty()) PaymentLines(group.payments, state.today)
            Spacer(Modifier.height(20.dp))
            BasicText(pluralStringResource(Res.plurals.group_progress, state.measuredCount, state.measuredCount, state.members.size), style = type.body15.copy(color = colors.textPrimary))
            Spacer(Modifier.height(10.dp))
            ProgressSegments(done = state.measuredCount, total = state.members.size)
            Spacer(Modifier.height(8.dp))
            if (state.members.isEmpty()) {
                BasicText(stringResource(Res.string.group_no_members), modifier = Modifier.padding(top = 12.dp), style = type.body15.copy(color = colors.textSecondary))
            }
            state.members.forEach { row -> MemberRowView(row, onClick = { onOpenMember(row.order.id) }) }
        }

        state.sheet?.let { draft ->
            AddMemberSheet(state, draft, viewModel)
        }
        state.collect?.let { draft ->
            CollectSheet(draft, viewModel::updateCollect, viewModel::saveCollect, onDeliverWithout = {}, onDismiss = viewModel::closeCollect)
        }
        if (state.deliverySheet) {
            BottomSheet(stringResource(Res.string.group_delivery_title), onDismiss = viewModel::closeDelivery) {
                DateWheel(selected = viewModel.defaultDelivery(), onSelect = { viewModel.setDelivery(it) }, from = state.today)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LinkButton(stringResource(Res.string.group_delivery_remove), {
                        viewModel.setDelivery(null)
                        viewModel.closeDelivery()
                    })
                    PrimaryButton(stringResource(Res.string.action_ok), viewModel::closeDelivery)
                }
            }
        }
    }
}

/** Barre de progression en segments : un par membre, plein quand il est mesuré. */
@Composable
private fun ProgressSegments(done: Int, total: Int) {
    if (total == 0) return
    val colors = TelaTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (i < done) colors.inverse else colors.track))
        }
    }
}

@Composable
private fun MemberRowView(row: MemberRow, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val order = row.order
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(order.clientName, style = type.body17Medium.copy(color = colors.textPrimary))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(listOfNotNull(order.groupRole, order.title).joinToString(" · "), style = type.body15.copy(color = colors.textSecondary))
                    row.adjustments.take(2).forEach { (def, diff) ->
                        val sign = if (diff > 0) "+" else "−"
                        BasicText(
                            "${def.shortName.lowercase()} $sign${Format.measurementWithUnit(kotlin.math.abs(diff))}",
                            modifier = Modifier.clip(CircleShape).background(colors.accentLight).padding(horizontal = 8.dp, vertical = 2.dp),
                            style = type.label12Strong.copy(color = colors.textPrimary),
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            // Une seule couleur de pastille pour l'instant (voir le plan).
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (order.memberStatus == MemberStatus.Waiting) {
                    Box(Modifier.size(8.dp).border(1.5.dp, colors.textTertiary, CircleShape))
                } else {
                    Dot(colors.statusNeutral)
                }
                BasicText(
                    stringResource(
                        when (order.memberStatus) {
                            MemberStatus.Waiting -> Res.string.group_member_waiting
                            MemberStatus.Measured -> Res.string.group_member_measured
                            MemberStatus.Validated -> Res.string.group_member_validated
                        }
                    ),
                    style = type.body15.copy(color = colors.textPrimary),
                )
            }
        }
        Hairline()
    }
}

@Composable
private fun AddMemberSheet(state: GroupState, draft: MemberDraft, viewModel: GroupViewModel) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    BottomSheet(stringResource(Res.string.group_sheet_title), onDismiss = viewModel::closeSheet) {
        SearchPill(draft.query, viewModel::onSheetQuery, stringResource(Res.string.group_sheet_search))
        if (draft.clientId == null) {
            state.sheetMatches.forEach { client ->
                Row(
                    Modifier.fillMaxWidth().clickable { viewModel.onSheetClient(client) }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(client.name, modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textPrimary))
                    CheckCircle(false)
                }
                Hairline()
            }
            draft.newClientName?.let { name ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelaIcon(TelaIcons.Plus, colors.textPrimary)
                    BasicText(stringResource(Res.string.group_sheet_create, name), style = type.body15.copy(color = colors.textPrimary))
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(draft.query, modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textPrimary))
                CheckCircle(true)
            }
            Hairline()
        }
        Spacer(Modifier.height(16.dp))
        LabeledField(stringResource(Res.string.group_sheet_role)) {
            LineTextField(
                value = draft.role,
                onValueChange = viewModel::onSheetRole,
                placeholder = stringResource(Res.string.group_sheet_role_placeholder),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )
        }
        if (state.knownRoles.isNotEmpty()) {
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.knownRoles.take(4).forEach { role -> ChoiceChip(role, draft.role == role, { viewModel.onSheetRole(role) }) }
            }
        }
        Spacer(Modifier.height(16.dp))
        BasicText(stringResource(Res.string.group_sheet_template), style = type.label13.copy(color = colors.textSecondary))
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.templates.take(4).forEach { t -> ChoiceChip(t.name, draft.templateId == t.id, { viewModel.onSheetTemplate(t.id) }) }
        }
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PrimaryButton(stringResource(Res.string.group_sheet_add), viewModel::addMember, enabled = draft.canAdd)
        }
    }
}

// ---------------------------------------------------------------- Paiement du groupe

@Composable
fun GroupPaymentScreen(viewModel: GroupPaymentViewModel, onDone: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    val group = state.group ?: return
    PaymentScreen(
        payment = state.payment,
        headerTitle = stringResource(Res.string.group_payment),
        breadcrumb = listOf(group.name),
        nextLabel = stringResource(Res.string.group_validate),
        onKey = viewModel::onKey,
        onAdvance = viewModel::onAdvance,
        onNext = viewModel::save,
        onBack = onBack,
    )
}
