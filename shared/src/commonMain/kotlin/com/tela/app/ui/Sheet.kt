package com.tela.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.tela.app.theme.TelaTheme

/**
 * Nombre de feuilles du bas ouvertes : la barre d'onglets, dessinée par-dessus les écrans, se
 * masque tant qu'il y en a une (sinon elle cacherait le bas de la feuille).
 */
val LocalOpenSheets = staticCompositionLocalOf<MutableIntState?> { null }

/**
 * Feuille du bas : voile sur l'écran (fond/voile) et panneau arrondi avec poignée.
 * À placer en dernier dans un Box plein écran ; toucher le voile ferme la feuille.
 */
@Composable
fun BottomSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = TelaTheme.colors
    SheetBackHandler(onDismiss)
    val openSheets = LocalOpenSheets.current
    DisposableEffect(openSheets) {
        openSheets?.let { it.intValue++ }
        onDispose { openSheets?.let { it.intValue-- } }
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 24.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(colors.surface)
                // Les touches dans la feuille ne doivent pas la fermer.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        ) {
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(colors.handle))
            }
            // Le contenu défile si la feuille est plus haute que l'écran (fiche Tâche, clavier ouvert).
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(8.dp))
                BasicText(title, style = TelaTheme.typography.input24.copy(color = colors.textPrimary))
                Spacer(Modifier.height(20.dp))
                content()
            }
        }
    }
}

/** Puce de choix (zone du corps, gabarit…). */
@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    Box(
        modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (selected) colors.accent else colors.neutral)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            style = TelaTheme.typography.body15Medium.copy(color = if (selected) colors.textOnAccent else colors.textPrimary),
        )
    }
}

