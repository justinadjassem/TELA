@file:OptIn(ExperimentalLayoutApi::class)

package com.tela.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.time_hour
import com.tela.app.resources.time_minutes
import com.tela.app.resources.time_none
import com.tela.app.theme.TelaTheme
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * Heure d'un rendez-vous, facultative : l'heure (7 h à 20 h) puis les minutes par quart d'heure,
 * ou « Sans heure » (le rendez-vous s'affiche alors « Dans la journée »).
 */
@Composable
fun TimeChoice(time: LocalTime?, onChange: (LocalTime?) -> Unit, modifier: Modifier = Modifier) {
    val type = TelaTheme.typography
    val colors = TelaTheme.colors
    Column(modifier) {
        BasicText(stringResource(Res.string.time_hour), style = type.label13.copy(color = colors.textSecondary))
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip(stringResource(Res.string.time_none), time == null, { onChange(null) })
            (7..20).forEach { hour ->
                ChoiceChip("$hour h", time?.hour == hour, { onChange(LocalTime(hour, time?.minute ?: 0)) })
            }
        }
        if (time != null) {
            Spacer(Modifier.height(14.dp))
            BasicText(stringResource(Res.string.time_minutes), style = type.label13.copy(color = colors.textSecondary))
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 15, 30, 45).forEach { minute ->
                    ChoiceChip(":" + minute.toString().padStart(2, '0'), time.minute == minute, { onChange(LocalTime(time.hour, minute)) })
                }
            }
        }
    }
}
