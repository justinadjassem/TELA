package com.tela.app.feature.measures

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.tela.app.data.Format
import com.tela.app.data.MeasurementDefinition
import com.tela.app.resources.Res
import com.tela.app.resources.client_edit_measurements
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.Hairline
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Grille des mesures (fiche client, détail de commande) : trois par ligne, valeur en grand,
 * nom court et code dessous, « Modifier » en dernière case.
 */
@Composable
fun MeasurementGrid(fields: List<MeasurementDefinition>, values: Map<String, Double>, onEdit: (() -> Unit)?) {
    val cells: List<MeasurementDefinition?> = if (onEdit != null) fields + null else fields
    cells.chunked(3).forEach { rowCells ->
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            rowCells.forEach { def ->
                Box(Modifier.weight(1f)) {
                    if (def == null) {
                        EditCell { onEdit?.invoke() }
                    } else {
                        MeasurementCell(def.shortName, def.code, values[def.id])
                    }
                }
            }
            repeat(3 - rowCells.size) { Spacer(Modifier.weight(1f)) }
        }
        Hairline()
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
