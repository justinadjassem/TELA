package com.tela.app.feature.clients

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Format
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.Order
import com.tela.app.data.OrderStatus
import com.tela.app.resources.Res
import com.tela.app.resources.history_link
import com.tela.app.resources.action_save
import com.tela.app.resources.client_all_templates
import com.tela.app.resources.client_call
import com.tela.app.resources.client_current_order
import com.tela.app.resources.client_edit_measurements
import com.tela.app.resources.client_new_order
import com.tela.app.resources.client_no_measurements
import com.tela.app.resources.client_note_placeholder
import com.tela.app.resources.client_order_delivery
import com.tela.app.resources.client_order_remaining
import com.tela.app.resources.client_step
import com.tela.app.resources.client_units
import com.tela.app.resources.client_units_updated
import com.tela.app.resources.measures_all
import com.tela.app.resources.measures_invalid
import com.tela.app.resources.measures_step
import com.tela.app.resources.measures_unit
import com.tela.app.resources.status_delivered
import com.tela.app.resources.status_fitting
import com.tela.app.resources.status_in_progress
import com.tela.app.resources.status_ready
import com.tela.app.resources.status_todo
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.Dot
import com.tela.app.ui.Hairline
import com.tela.app.ui.HeaderIconButton
import com.tela.app.ui.LineTextField
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** 22 Fiche client */
@Composable
fun ClientDetailScreen(
    viewModel: ClientDetailViewModel,
    onEditMeasurements: (templateId: String?) -> Unit,
    onHistory: () -> Unit,
    onNewOrder: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val note by viewModel.note.collectAsStateWithLifecycle()
    val client = state.client ?: return
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val uriHandler = LocalUriHandler.current

    PageScaffold(
        title = client.name,
        onBack = onBack,
        breadcrumb = buildList {
            add(stringResource(Res.string.client_step))
            if (client.phoneNumber.isNotEmpty()) add(PhoneRules.display(client.phoneNumber))
        },
        headerAction = if (client.phoneNumber.isEmpty()) null else {
            {
                HeaderIconButton(TelaIcons.Phone, stringResource(Res.string.client_call)) {
                    // Ouvre le composeur du téléphone, sans appeler directement.
                    runCatching { uriHandler.openUri("tel:${client.phoneNumber}") }
                }
            }
        },
        bottomAction = { PrimaryButton(stringResource(Res.string.client_new_order), onNewOrder) },
    ) {
        // Puces des gabarits
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip(stringResource(Res.string.client_all_templates), state.selectedTemplateId == null) {
                viewModel.selectTemplate(null)
            }
            state.templates.forEach { t ->
                Chip(t.name, state.selectedTemplateId == t.id) { viewModel.selectTemplate(t.id) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Hairline()

        // Grille des mesures, trois par ligne, « Modifier » en dernière case.
        val shown = state.shownMeasurements
        if (shown.isEmpty()) {
            BasicText(
                stringResource(Res.string.client_no_measurements),
                modifier = Modifier.padding(top = 14.dp),
                style = type.body15.copy(color = colors.textSecondary),
            )
        }
        val cells: List<MeasurementDefinition?> = shown + null
        cells.chunked(3).forEach { rowCells ->
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                rowCells.forEach { def ->
                    Box(Modifier.weight(1f)) {
                        if (def == null) {
                            EditCell { onEditMeasurements(state.selectedTemplateId) }
                        } else {
                            MeasurementCell(def.shortName, def.code, client.measurements[def.id])
                        }
                    }
                }
                repeat(3 - rowCells.size) { Spacer(Modifier.weight(1f)) }
            }
            Hairline()
        }
        Spacer(Modifier.height(10.dp))
        BasicText(
            client.measurementsUpdatedOn?.let {
                stringResource(Res.string.client_units_updated, Format.shortDate(it))
            } ?: stringResource(Res.string.client_units),
            style = type.label13.copy(color = colors.textSecondary),
        )
        // Les mesures sont versionnées : chaque mise à jour garde l'ancienne valeur.
        if (state.versionCount > 0) {
            BasicText(
                pluralStringResource(Res.plurals.history_link, state.versionCount, state.versionCount),
                modifier = Modifier.padding(top = 6.dp).clickable(role = Role.Button, onClick = onHistory),
                style = type.label13.copy(color = colors.textPrimary, textDecoration = TextDecoration.Underline),
            )
        }

        // Commande en cours
        state.currentOrder?.let { order ->
            Spacer(Modifier.height(28.dp))
            BasicText(
                stringResource(Res.string.client_current_order),
                style = type.label13.copy(color = colors.textSecondary),
            )
            Spacer(Modifier.height(10.dp))
            CurrentOrderRow(order)
            Hairline()
        }

        // Note libre, enregistrée au fil de la saisie.
        Spacer(Modifier.height(20.dp))
        if (note != null) {
            NoteField(note.orEmpty(), viewModel::onNoteChange)
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    Box(
        Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (selected) colors.accent else colors.neutral)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            style = TelaTheme.typography.body15Medium.copy(
                color = if (selected) colors.textOnAccent else colors.textPrimary,
            ),
        )
    }
}

@Composable
private fun MeasurementCell(label: String, code: String, value: Double?) {
    val colors = TelaTheme.colors
    Column {
        BasicText(
            value?.let(Format::measurement) ?: "—",
            style = TelaTheme.typography.value28.copy(color = if (value == null) colors.textTertiary else colors.textPrimary),
        )
        // Nom et code dans un même texte, qui passe à la ligne sans déborder sur la case voisine.
        val codeStyle = TelaTheme.typography.label12Strong.toSpanStyle().copy(color = colors.textTertiary)
        BasicText(
            buildAnnotatedString {
                append(label)
                if (code.isNotEmpty()) {
                    append("\u00A0\u00A0")
                    withStyle(codeStyle) { append(code) }
                }
            },
            modifier = Modifier.padding(end = 8.dp),
            style = TelaTheme.typography.label13.copy(color = colors.textSecondary),
        )
    }
}

@Composable
private fun EditCell(onClick: () -> Unit) {
    val colors = TelaTheme.colors
    Column(Modifier.clip(TelaShapes.small).clickable(role = Role.Button, onClick = onClick)) {
        Box(Modifier.height(32.dp), contentAlignment = Alignment.CenterStart) {
            TelaIcon(TelaIcons.Pencil, colors.textPrimary)
        }
        BasicText(
            stringResource(Res.string.client_edit_measurements),
            style = TelaTheme.typography.label13.copy(color = colors.textSecondary),
        )
    }
}

private object TelaShapes {
    val small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
}

@Composable
private fun CurrentOrderRow(order: Order) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            BasicText(order.title, style = type.body17Medium.copy(color = colors.textPrimary))
            val parts = buildList {
                order.deliveryDate?.let { add(stringResource(Res.string.client_order_delivery, Format.shortDayDate(it))) }
                if (order.remainingToPay > 0) {
                    add(stringResource(Res.string.client_order_remaining, Format.amount(order.remainingToPay)))
                }
            }
            if (parts.isNotEmpty()) {
                BasicText(parts.joinToString(" · "), style = type.label13.copy(color = colors.textSecondary))
            }
        }
        Spacer(Modifier.width(12.dp))
        Dot(if (order.status == OrderStatus.Todo) colors.statusNeutral else colors.accent)
        Spacer(Modifier.width(6.dp))
        BasicText(stringResource(order.status.label()), style = type.label13.copy(color = colors.textPrimary))
    }
}

internal fun OrderStatus.label(): StringResource = when (this) {
    OrderStatus.Todo -> Res.string.status_todo
    OrderStatus.InProgress -> Res.string.status_in_progress
    OrderStatus.Fitting -> Res.string.status_fitting
    OrderStatus.Ready -> Res.string.status_ready
    OrderStatus.Delivered -> Res.string.status_delivered
}

@Composable
private fun NoteField(value: String, onValueChange: (String) -> Unit) {
    val colors = TelaTheme.colors
    val style = TelaTheme.typography.body15
    BasicTextField(
        value = value,
        onValueChange = { onValueChange(it.take(500)) },
        modifier = Modifier.fillMaxWidth(),
        textStyle = style.copy(color = colors.textBody),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    BasicText(
                        stringResource(Res.string.client_note_placeholder),
                        style = style.copy(color = colors.textTertiary),
                    )
                }
                inner()
            }
        },
    )
}

/** Saisie simple des mesures d'un client (version provisoire de l'écran 10, voir étape 7). */
@Composable
fun EditMeasurementsScreen(
    viewModel: EditMeasurementsViewModel,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    val client = state.client ?: return
    val colors = TelaTheme.colors
    val invalid = state.invalidIds
    PageScaffold(
        title = state.template?.name ?: stringResource(Res.string.measures_all),
        onBack = onBack,
        breadcrumb = listOf(client.name, stringResource(Res.string.measures_step)),
        bottomAction = {
            PrimaryButton(stringResource(Res.string.action_save), viewModel::save, enabled = invalid.isEmpty())
        },
    ) {
        if (invalid.isNotEmpty()) {
            BasicText(
                stringResource(Res.string.measures_invalid),
                modifier = Modifier.padding(bottom = 12.dp),
                style = TelaTheme.typography.label13.copy(color = colors.textPrimary),
            )
        }
        state.fields.forEachIndexed { index, def ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        def.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = TelaTheme.typography.body15.copy(
                            color = if (def.id in invalid) colors.textAccent else colors.textPrimary,
                        ),
                    )
                    BasicText(def.code, style = TelaTheme.typography.label12Strong.copy(color = colors.textTertiary))
                }
                LineTextField(
                    value = state.drafts[def.id].orEmpty(),
                    onValueChange = { viewModel.onChange(def.id, it) },
                    placeholder = "—",
                    modifier = Modifier.width(110.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = if (index == state.fields.lastIndex) ImeAction.Done else ImeAction.Next,
                    ),
                    trailing = {
                        BasicText(
                            stringResource(Res.string.measures_unit),
                            style = TelaTheme.typography.body15.copy(color = colors.textTertiary),
                        )
                    },
                )
            }
        }
    }
}
