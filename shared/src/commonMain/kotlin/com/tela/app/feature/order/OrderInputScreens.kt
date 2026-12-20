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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tela.app.data.BodyZone
import com.tela.app.data.Format
import com.tela.app.data.MeasureEntryMode
import com.tela.app.feature.measures.MeasurementsForm
import com.tela.app.resources.Res
import com.tela.app.resources.order_other_count
import com.tela.app.resources.action_erase
import com.tela.app.resources.action_ok
import com.tela.app.resources.order_advance
import com.tela.app.resources.order_advance_none
import com.tela.app.resources.order_advance_other
import com.tela.app.resources.order_advance_other_value
import com.tela.app.resources.order_currency
import com.tela.app.resources.order_delivery_title
import com.tela.app.resources.order_fitting
import com.tela.app.resources.order_fitting_choose
import com.tela.app.resources.order_fitting_remove
import com.tela.app.resources.order_fitting_title
import com.tela.app.resources.order_measure_card
import com.tela.app.resources.order_measure_context
import com.tela.app.resources.measures_mode_all
import com.tela.app.resources.measures_mode_one
import com.tela.app.resources.measures_type
import com.tela.app.resources.order_measure_all_title
import com.tela.app.resources.order_measure_done
import com.tela.app.resources.order_measure_next
import com.tela.app.resources.order_measure_none
import com.tela.app.resources.order_header
import com.tela.app.resources.order_next
import com.tela.app.resources.order_step_count
import com.tela.app.resources.order_skip
import com.tela.app.resources.order_other_deliveries
import com.tela.app.resources.order_other_none
import com.tela.app.resources.order_price_title
import com.tela.app.resources.order_remaining
import com.tela.app.resources.order_step_delivery
import com.tela.app.resources.order_step_measures
import com.tela.app.resources.order_step_payment
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.DateWheel
import com.tela.app.ui.Dot
import com.tela.app.ui.Keypad
import com.tela.app.ui.LinkButton
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.ValueWheel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Grand nombre saisi (mesure, prix) avec curseur orange et unité. */
@Composable
private fun BigValue(value: String, unit: String, placeholder: String = "0") {
    val colors = TelaTheme.colors
    val big = TextStyle(fontFamily = TelaTheme.typography.title30.fontFamily, fontSize = 72.sp, lineHeight = 76.sp, letterSpacing = (-0.03).em)
    Row(verticalAlignment = Alignment.Bottom) {
        BasicText(value.ifEmpty { placeholder }, style = big.copy(color = if (value.isEmpty()) colors.track else colors.textPrimary))
        Box(Modifier.padding(bottom = 10.dp, start = 4.dp).width(3.dp).height(58.dp).background(colors.accent))
        BasicText(unit, modifier = Modifier.padding(start = 6.dp, bottom = 10.dp), style = TelaTheme.typography.title30.copy(color = colors.textSecondary))
    }
}

// ---------------------------------------------------------------- 10 Mesures (04/07)

/**
 * Prise de mesures, en deux affichages au choix : une par une (roue qui défile, saisie au
 * pavé en touchant la valeur) ou toutes sur un écran (sections repliables, codes).
 */
@Composable
fun OrderMeasureScreen(
    state: NewOrderState,
    onStart: () -> Unit,
    onMode: (MeasureEntryMode) -> Unit,
    onKey: (Char) -> Unit,
    onStartTyping: () -> Unit,
    onWheel: (Double) -> Unit,
    onIncrement: (Double) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onAllChange: (String, String) -> Unit,
    onToggleZone: (BodyZone) -> Unit,
    onFinishAll: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) { onStart() }
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val fields = state.fields
    val field = state.currentField
    val oneByOne = state.entryMode == MeasureEntryMode.OneByOne
    var typingOpen by remember(state.measureIndex) { mutableStateOf(false) }
    val typing = typingOpen
    val openTyping = {
        onStartTyping()
        typingOpen = true
    }

    Column(Modifier.fillMaxSize().background(colors.surface)) {
        Box(Modifier.weight(1f)) {
            OrderStepScaffold(
                step = 4,
                stepName = Res.string.order_step_measures,
                title = when {
                    fields.isEmpty() -> stringResource(Res.string.order_measure_none)
                    oneByOne -> field?.name.orEmpty()
                    else -> stringResource(Res.string.order_measure_all_title, state.template?.name?.lowercase().orEmpty())
                },
                onBack = onBack,
                onNext = if (oneByOne || fields.isEmpty()) null else onFinishAll,
                nextEnabled = state.invalidDrafts.isEmpty(),
                bottomInsets = !(oneByOne && typing),
            ) {
                if (fields.isEmpty()) {
                    PrimaryButton(stringResource(Res.string.order_measure_done), onNext)
                    return@OrderStepScaffold
                }
                ModeSwitch(state.entryMode, onMode)
                Spacer(Modifier.height(12.dp))
                if (!oneByOne) {
                    MeasurementsForm(
                        fields = fields,
                        drafts = state.allDrafts,
                        invalid = state.invalidDrafts,
                        collapsed = state.collapsedZones,
                        onToggleZone = onToggleZone,
                        onChange = onAllChange,
                        reference = state.client?.measurements.orEmpty(),
                    )
                    return@OrderStepScaffold
                }
                if (field == null) return@OrderStepScaffold
                ValueWheel(
                    value = Format.parseMeasurement(state.measureInput),
                    text = state.measureInput,
                    onValue = onWheel,
                    onTapValue = { if (typingOpen) typingOpen = false else openTyping() },
                    editing = typing,
                    rows = if (typing) 3 else 5,
                )
                val cardValue = state.client?.measurements?.get(field.id)
                val context = buildList {
                    add(stringResource(Res.string.order_measure_context, state.template?.name.orEmpty(), state.measureIndex + 1, fields.size))
                    if (cardValue != null) add(stringResource(Res.string.order_measure_card, Format.measurementWithUnit(cardValue)))
                    add(field.code)
                }.joinToString(" · ")
                BasicText(context, style = type.label13.copy(color = colors.textSecondary))
                // Pavé ouvert : on masque les incréments pour garder « Suivante » visible.
                if (!typing) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val steps = state.padIncrements
                        listOf(-steps.large, -steps.small, steps.small, steps.large).forEach { delta ->
                            val label = (if (delta < 0) "− " else "+ ") + Format.unitValue(kotlin.math.abs(delta))
                            SoftButton(label, { onIncrement(delta) }, Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftButton(stringResource(Res.string.order_skip), onSkip)
                        if (!typing) SoftButton(stringResource(Res.string.measures_type), openTyping)
                    }
                    val nextName = fields.getOrNull(state.measureIndex + 1)?.shortName
                    PrimaryButton(
                        if (nextName != null) stringResource(Res.string.order_measure_next, nextName) else stringResource(Res.string.order_measure_done),
                        onNext,
                    )
                }
            }
        }
        if (oneByOne && typing && field != null) {
            // En pouces, la touche « ¼ » remplace la virgule : ¼, ½, ¾ à chaque appui.
            val bottomLeft = if (Format.unit == com.tela.app.data.MeasureUnit.Inch) FRACTION_KEY.toString() else ","
            Keypad(bottomLeft, onKey = { onKey(it.first()) }, eraseLabel = stringResource(Res.string.action_erase))
        }
    }
}

/** Sélecteur « Une par une / Toutes ». */
@Composable
private fun ModeSwitch(mode: MeasureEntryMode, onMode: (MeasureEntryMode) -> Unit) {
    val colors = TelaTheme.colors
    Row(
        Modifier.clip(CircleShape).background(colors.neutral).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(MeasureEntryMode.OneByOne to Res.string.measures_mode_one, MeasureEntryMode.All to Res.string.measures_mode_all).forEach { (m, label) ->
            val selected = m == mode
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (selected) colors.surface else colors.neutral)
                    .clickable(role = Role.Tab) { onMode(m) }
                    .semantics { this.selected = selected }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                BasicText(
                    stringResource(label),
                    style = TelaTheme.typography.label13.copy(color = if (selected) colors.textPrimary else colors.textSecondary),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- 11 Livraison (05/07)

@Composable
fun OrderDeliveryScreen(
    state: NewOrderState,
    onStart: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onFitting: () -> Unit,
    onFittingSelect: (LocalDate) -> Unit,
    onFittingClose: () -> Unit,
    onFittingRemove: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) { onStart() }
    val colors = TelaTheme.colors
    val model = state.template?.name?.lowercase().orEmpty()
    Box(Modifier.fillMaxSize()) {
        OrderStepScaffold(
            step = 5,
            stepName = Res.string.order_step_delivery,
            title = stringResource(Res.string.order_delivery_title, model),
            onBack = onBack,
            onNext = onNext,
            nextEnabled = state.deliveryDate != null,
            onSkip = onSkip,
        ) {
            val delivery = state.deliveryDate ?: return@OrderStepScaffold
            DateWheel(selected = delivery, onSelect = onSelect, from = state.today)
            Spacer(Modifier.height(20.dp))
            InfoRow(
                dotColor = colors.accent,
                label = stringResource(Res.string.order_fitting),
                value = state.fittingDate?.let(Format::shortDayDate) ?: stringResource(Res.string.order_fitting_choose),
                onClick = onFitting,
            )
            Spacer(Modifier.height(10.dp))
            InfoRow(
                dotColor = null,
                label = stringResource(Res.string.order_other_deliveries),
                value = if (state.otherDeliveriesThatDay == 0) stringResource(Res.string.order_other_none)
                else pluralStringResource(Res.plurals.order_other_count, state.otherDeliveriesThatDay, state.otherDeliveriesThatDay),
            )
        }
        if (state.fittingSheet) {
            val fitting = state.fittingDate ?: state.today
            BottomSheet(stringResource(Res.string.order_fitting_title), onDismiss = onFittingClose) {
                DateWheel(selected = fitting, onSelect = onFittingSelect, from = state.today)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LinkButton(stringResource(Res.string.order_fitting_remove), onFittingRemove)
                    PrimaryButton(stringResource(Res.string.action_ok), onFittingClose)
                }
            }
        }
    }
}

/** Ligne grise « Essayage · jeu. 8 oct. › » ou « Reste à payer · 45 000 F ». */
@Composable
internal fun InfoRow(dotColor: Color?, label: String, value: String, onClick: (() -> Unit)? = null) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.soft)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dotColor != null) Dot(dotColor) else HollowDot()
        BasicText(label, modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textPrimary))
        BasicText(value, style = type.body15Medium.copy(color = colors.textPrimary))
        if (onClick != null) TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
    }
}

@Composable
private fun HollowDot() {
    Box(
        Modifier
            .width(8.dp)
            .height(8.dp)
            .border(1.5.dp, TelaTheme.colors.textTertiary, CircleShape)
    )
}

// ---------------------------------------------------------------- 12 Paiement (06/07)

@Composable
fun OrderPaymentScreen(
    state: NewOrderState,
    onKey: (String) -> Unit,
    onAdvance: (AdvanceChoice) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) = PaymentScreen(
    payment = state.payment,
    headerTitle = stringResource(Res.string.order_header),
    breadcrumb = listOf(stringResource(Res.string.order_step_payment), stringResource(Res.string.order_step_count, "06")),
    nextLabel = stringResource(Res.string.order_next),
    onKey = onKey,
    onAdvance = onAdvance,
    onNext = onNext,
    onBack = onBack,
)

/** Prix au pavé numérique, avance proposée ou saisie, reste à payer. */
@Composable
fun PaymentScreen(
    payment: PaymentDraft,
    headerTitle: String,
    breadcrumb: List<String>,
    nextLabel: String,
    onKey: (String) -> Unit,
    onAdvance: (AdvanceChoice) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxSize().background(colors.surface)) {
        Box(Modifier.weight(1f)) {
            PageScaffold(
                title = stringResource(Res.string.order_price_title),
                onBack = onBack,
                headerTitle = headerTitle,
                breadcrumb = breadcrumb,
                bottomInsets = false,
            ) {
                BigValue(payment.priceInput.toLongOrNull()?.let(Format::thousands).orEmpty(), stringResource(Res.string.order_currency))
                Spacer(Modifier.height(20.dp))
                BasicText(stringResource(Res.string.order_advance), style = type.label13.copy(color = colors.textSecondary))
                Spacer(Modifier.height(8.dp))
                val (low, high) = payment.advanceSuggestions
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(stringResource(Res.string.order_advance_none), payment.advanceChoice == AdvanceChoice.None, { onAdvance(AdvanceChoice.None) })
                    if (low > 0) ChoiceChip(Format.thousands(low), payment.advanceChoice == AdvanceChoice.Low, { onAdvance(AdvanceChoice.Low) })
                    if (high > 0 && high != low) ChoiceChip(Format.thousands(high), payment.advanceChoice == AdvanceChoice.High, { onAdvance(AdvanceChoice.High) })
                    ChoiceChip(stringResource(Res.string.order_advance_other), payment.advanceChoice == AdvanceChoice.Other, { onAdvance(AdvanceChoice.Other) })
                }
                if (payment.advanceChoice == AdvanceChoice.Other) {
                    BasicText(
                        stringResource(Res.string.order_advance_other_value, Format.amount(payment.advance)),
                        modifier = Modifier.padding(top = 10.dp),
                        style = type.body15Medium.copy(color = colors.textAccent),
                    )
                }
                Spacer(Modifier.height(12.dp))
                InfoRow(null, stringResource(Res.string.order_remaining), Format.amount(payment.remaining))
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    PrimaryButton(nextLabel, onNext, enabled = payment.price > 0)
                }
            }
        }
        Keypad("000", onKey = onKey, eraseLabel = stringResource(Res.string.action_erase))
    }
}
