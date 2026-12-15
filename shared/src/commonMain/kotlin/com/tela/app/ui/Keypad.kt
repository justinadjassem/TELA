package com.tela.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tela.app.theme.TelaTheme

/**
 * Pavé numérique de la maquette (écrans 10 et 12), sans le clavier du téléphone.
 * [bottomLeft] : touche en bas à gauche (« , » pour une mesure, « 000 » pour un prix).
 * Les touches envoient leur texte ; l'effacement envoie « < ».
 */
@Composable
fun Keypad(bottomLeft: String, onKey: (String) -> Unit, eraseLabel: String, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(bottomLeft, "0", "<"))
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.neutral)
            .navigationBarsPadding()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val isErase = key == "<"
                    Box(
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isErase) colors.neutral else colors.surface)
                            .clickable(role = Role.Button) { onKey(key) }
                            .then(if (isErase) Modifier.semantics { contentDescription = eraseLabel } else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isErase) {
                            TelaIcon(TelaIcons.Backspace, colors.textPrimary)
                        } else {
                            BasicText(key, style = TelaTheme.typography.input24.copy(color = colors.textPrimary))
                        }
                    }
                }
            }
        }
    }
}
