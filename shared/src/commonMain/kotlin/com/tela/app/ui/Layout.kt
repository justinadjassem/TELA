package com.tela.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.action_back
import com.tela.app.theme.TelaTheme
import org.jetbrains.compose.resources.stringResource

/** En-tête retour : bouton rond à gauche, titre de section centré. */
@Composable
fun BackHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().height(44.dp)) {
        BackButton(
            contentDescription = stringResource(Res.string.action_back),
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        BasicText(
            title,
            modifier = Modifier.align(Alignment.Center),
            style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary),
        )
    }
}

/** Encart conseil : court texte d'aide sur fond doux. */
@Composable
fun TipCard(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TelaTheme.colors.soft)
            .padding(16.dp),
        style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary),
    )
}
