package com.tela.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.zone_collapse
import com.tela.app.resources.zone_expand
import com.tela.app.theme.TelaTheme
import org.jetbrains.compose.resources.stringResource

/**
 * En-tête de section repliable : titre, éléments à droite (compteur, pastille…), chevron
 * tourné vers le bas quand la section est dépliée, puis filet.
 */
@Composable
fun CollapsibleHeader(
    title: String,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    val colors = TelaTheme.colors
    val actionLabel = stringResource(if (collapsed) Res.string.zone_expand else Res.string.zone_collapse)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = actionLabel }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(title, modifier = Modifier.weight(1f), style = TelaTheme.typography.body15Medium.copy(color = colors.textPrimary))
        trailing()
        Spacer(Modifier.width(8.dp))
        TelaIcon(TelaIcons.ChevronRight, colors.textSecondary, Modifier.rotate(if (collapsed) 0f else 90f))
    }
    Box(Modifier.fillMaxWidth().height(1.5.dp).background(colors.borderSubtle))
}
