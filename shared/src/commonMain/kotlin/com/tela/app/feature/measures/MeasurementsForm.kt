package com.tela.app.feature.measures

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tela.app.data.BodyZone
import com.tela.app.data.Format
import com.tela.app.data.MeasureUnit
import com.tela.app.data.MeasurementDefinition
import com.tela.app.feature.templates.label
import com.tela.app.resources.Res
import com.tela.app.resources.measures_invalid
import com.tela.app.resources.measures_invalid_inch
import com.tela.app.resources.unit_word_cm
import com.tela.app.resources.unit_word_inch
import com.tela.app.resources.measures_card_value
import com.tela.app.resources.measures_filled
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.CollapsibleHeader
import com.tela.app.ui.Hairline
import com.tela.app.ui.LineTextField
import org.jetbrains.compose.resources.stringResource

/**
 * Toutes les mesures sur un écran : sections « Haut du corps » / « Bas du corps » repliables,
 * chaque mesure avec son code et, en face, sa valeur en cm.
 *
 * [reference] : valeurs de la fiche client, rappelées sous une mesure quand la saisie en diffère.
 */
@Composable
fun MeasurementsForm(
    fields: List<MeasurementDefinition>,
    drafts: Map<String, String>,
    invalid: Set<String>,
    collapsed: Set<BodyZone>,
    onToggleZone: (BodyZone) -> Unit,
    onChange: (id: String, value: String) -> Unit,
    reference: Map<String, Double> = emptyMap(),
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val last = fields.lastOrNull()?.id
    BodyZone.entries.forEachIndexed { index, zone ->
        val section = fields.filter { it.zone == zone }
        if (section.isEmpty()) return@forEachIndexed
        if (index > 0) Spacer(Modifier.height(16.dp))
        val isCollapsed = zone in collapsed
        CollapsibleHeader(stringResource(zone.label()), isCollapsed, onToggle = { onToggleZone(zone) }) {
            BasicText(
                stringResource(Res.string.measures_filled, section.count { drafts[it.id].orEmpty().isNotBlank() }, section.size),
                style = type.label13.copy(color = colors.textSecondary),
            )
        }
        if (isCollapsed) return@forEachIndexed
        section.forEach { def ->
            val draft = drafts[def.id].orEmpty()
            val bad = def.id in invalid
            val card = reference[def.id]
            val differs = card != null && Format.resolveMeasurement(draft, card)?.let { it != card } == true
            Column {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            BasicText(
                                def.name,
                                modifier = Modifier.weight(1f, fill = false),
                                style = type.body15.copy(color = if (bad) colors.textAccent else colors.textPrimary),
                            )
                            BasicText(
                                def.code,
                                modifier = Modifier.clip(CircleShape).background(colors.neutral).padding(horizontal = 8.dp, vertical = 2.dp),
                                style = type.label12Strong.copy(color = colors.textSecondary),
                            )
                        }
                        if (differs) {
                            BasicText(
                                stringResource(Res.string.measures_card_value, Format.measurementWithUnit(card!!)),
                                style = type.label12.copy(color = colors.textAccent),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    LineTextField(
                        value = draft,
                        onValueChange = { onChange(def.id, it) },
                        placeholder = "—",
                        modifier = Modifier.width(110.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = if (def.id == last) ImeAction.Done else ImeAction.Next,
                        ),
                        trailing = {
                            BasicText(Format.unitSymbol(), style = type.body15.copy(color = colors.textTertiary))
                        },
                    )
                }
                Hairline()
            }
        }
    }
}

/**
 * Nettoie une saisie de mesure : chiffres et une virgule, 5 caractères au plus. En pouces,
 * aussi les fractions (« 16 ¼ », « 16 1/4 »).
 */
fun cleanMeasureInput(value: String): String =
    if (Format.unit == MeasureUnit.Inch) {
        value.filter { it.isDigit() || it in ",./ \u00A0⅛¼⅜½⅝¾⅞" }.replace('.', ',').take(8)
    } else {
        value.filter { it.isDigit() || it == ',' || it == '.' }.replace('.', ',').take(5)
    }

/** Mesures dont la saisie n'est pas un nombre valide. */
fun invalidDrafts(drafts: Map<String, String>): Set<String> =
    drafts.filter { (_, v) -> v.isNotBlank() && Format.parseMeasurement(v) == null }.keys

/** « centimètres » ou « pouces », selon l'unité de l'atelier. */
@Composable
fun unitWord(): String =
    stringResource(if (Format.unit == MeasureUnit.Inch) Res.string.unit_word_inch else Res.string.unit_word_cm)

/** Message des saisies invalides, avec un exemple dans l'unité de l'atelier. */
@Composable
fun invalidMeasuresMessage(): String =
    stringResource(if (Format.unit == MeasureUnit.Inch) Res.string.measures_invalid_inch else Res.string.measures_invalid)
