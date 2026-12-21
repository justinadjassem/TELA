package com.tela.app.feature.order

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tela.app.data.Format
import com.tela.app.photos.LocalPhoto
import com.tela.app.resources.Res
import com.tela.app.resources.order_adjusted_title
import com.tela.app.resources.order_adjusted_only
import com.tela.app.resources.order_adjusted_only_hint
import com.tela.app.resources.order_adjusted_question
import com.tela.app.resources.order_adjusted_update
import com.tela.app.resources.order_adjusted_update_hint
import com.tela.app.resources.order_confirm
import com.tela.app.resources.order_currency
import com.tela.app.resources.order_step_summary
import com.tela.app.resources.order_summary_advance
import com.tela.app.resources.order_summary_delivery
import com.tela.app.resources.order_summary_fitting
import com.tela.app.resources.order_summary_for
import com.tela.app.resources.order_summary_measures
import com.tela.app.resources.order_summary_no_advance
import com.tela.app.resources.order_summary_no_delivery
import com.tela.app.resources.order_summary_no_fitting
import com.tela.app.resources.order_summary_remaining
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.AccentButton
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// ---------------------------------------------------------------- 13 Récapitulatif (07/07) et 14 Validation

@Composable
fun OrderSummaryScreen(
    state: NewOrderState,
    onConfirm: () -> Unit,
    onChooseUpdateCard: (Boolean) -> Unit,
    onCloseSheet: () -> Unit,
    onSaved: (orderId: String, clientId: String) -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(state.savedOrderId) {
        val id = state.savedOrderId
        val client = state.client
        if (id != null && client != null) onSaved(id, client.id)
    }
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val client = state.client
    Box(Modifier.fillMaxSize()) {
        OrderStepScaffold(
            step = 7,
            stepName = Res.string.order_step_summary,
            title = "",
            onBack = onBack,
            onNext = null,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(state.title, modifier = Modifier.weight(1f), style = type.input24.copy(color = colors.textPrimary))
                Row(
                    Modifier.clip(CircleShape).background(colors.neutral).padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelaIcon(TelaIcons.Calendar, colors.textPrimary)
                    BasicText(
                        state.deliveryDate?.let { stringResource(Res.string.order_summary_delivery, Format.shortDayDate(it)) }
                            ?: stringResource(Res.string.order_summary_no_delivery),
                        style = type.label13.copy(color = colors.textPrimary),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            // Montants cachés sans le droit « finances » (le patron fixera le prix).
            val finances = com.tela.app.data.Session.finances
            if (finances) Row(verticalAlignment = Alignment.Bottom) {
                BasicText(Format.thousands(state.price), style = type.title30.copy(fontSize = type.title30.fontSize * 1.8f, lineHeight = type.title30.lineHeight * 1.8f, color = colors.textPrimary))
                BasicText(stringResource(Res.string.order_currency), modifier = Modifier.padding(start = 8.dp, bottom = 8.dp), style = type.input24.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.height(16.dp))
            val forClient = client?.let { stringResource(Res.string.order_summary_for, it.name) }.orEmpty()
            SummaryLine(
                leading = { FabricSwatch(state.fabric?.photo) },
                text = listOfNotNull(state.fabric?.name, forClient.ifEmpty { null }).joinToString(" · "),
            )
            if (finances) SummaryLine(
                leading = { StatusCircle(state.advance > 0) },
                text = if (state.advance > 0) stringResource(Res.string.order_summary_advance, Format.amount(state.advance))
                else stringResource(Res.string.order_summary_no_advance),
            )
            if (finances && state.remaining > 0) {
                SummaryLine(leading = { StatusCircle(false) }, text = stringResource(Res.string.order_summary_remaining, Format.amount(state.remaining)))
            }
            SummaryLine(
                leading = { StatusCircle(false) },
                text = listOf(
                    state.fittingDate?.let { stringResource(Res.string.order_summary_fitting, Format.shortDayDate(it)) }
                        ?: stringResource(Res.string.order_summary_no_fitting),
                    stringResource(Res.string.order_summary_measures, state.values.size),
                ).joinToString(" · "),
            )
            // Photo du tissu en grand, comme la photo du modèle de la maquette.
            state.fabric?.photo?.let {
                Spacer(Modifier.height(20.dp))
                LocalPhoto(it, Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(20.dp)), maxSize = 1200)
            }
            Spacer(Modifier.height(24.dp))
            AccentButton(stringResource(Res.string.order_confirm), onConfirm)
        }

        if (state.adjustmentSheet) {
            AdjustmentSheet(state, onChooseUpdateCard, onConfirm, onCloseSheet)
        }
    }
}

@Composable
private fun SummaryLine(leading: @Composable () -> Unit, text: String) {
    Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        leading()
        BasicText(text, style = TelaTheme.typography.body15.copy(color = TelaTheme.colors.textPrimary))
    }
}

@Composable
private fun StatusCircle(done: Boolean) {
    val colors = TelaTheme.colors
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .then(if (done) Modifier.background(colors.accent) else Modifier.border(1.5.dp, colors.textPrimary, CircleShape)),
        contentAlignment = Alignment.Center,
    ) {
        if (done) TelaIcon(TelaIcons.Check, colors.textOnAccent)
    }
}

@Composable
private fun FabricSwatch(photo: String?) {
    val colors = TelaTheme.colors
    Box(Modifier.size(22.dp).clip(CircleShape).background(colors.track)) {
        LocalPhoto(photo, Modifier.fillMaxSize(), maxSize = 96)
    }
}

/** 14 Validation : une ou plusieurs mesures changent la fiche du client. */
@Composable
private fun AdjustmentSheet(
    state: NewOrderState,
    onChooseUpdateCard: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val adjustments = state.adjustments
    val firstName = state.client?.name?.substringBefore(' ').orEmpty()
    BottomSheet(pluralStringResource(Res.plurals.order_adjusted_title, adjustments.size, adjustments.size), onDismiss = onDismiss) {
        BasicText(stringResource(Res.string.order_adjusted_question), style = type.body15.copy(color = colors.textSecondary))
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.soft).padding(horizontal = 18.dp, vertical = 6.dp),
        ) {
            adjustments.forEach { a ->
                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(a.definition.name, modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textPrimary))
                    BasicText(
                        "${Format.measurement(a.before)}  →  ${Format.measurementWithUnit(a.after)}",
                        style = type.body15Medium.copy(color = colors.textPrimary),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ChoiceCard(
            title = stringResource(Res.string.order_adjusted_only),
            subtitle = stringResource(Res.string.order_adjusted_only_hint, firstName),
            selected = !state.updateClientCard,
            onClick = { onChooseUpdateCard(false) },
        )
        Spacer(Modifier.height(10.dp))
        ChoiceCard(
            title = stringResource(Res.string.order_adjusted_update),
            subtitle = stringResource(Res.string.order_adjusted_update_hint),
            selected = state.updateClientCard,
            onClick = { onChooseUpdateCard(true) },
        )
        Spacer(Modifier.height(20.dp))
        AccentButton(stringResource(Res.string.order_confirm), onConfirm)
    }
}

@Composable
private fun ChoiceCard(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = type.body15Medium.copy(color = colors.textPrimary))
            BasicText(subtitle, style = type.label13.copy(color = colors.textSecondary))
        }
        Spacer(Modifier.size(12.dp))
        CheckCircle(selected)
    }
}
