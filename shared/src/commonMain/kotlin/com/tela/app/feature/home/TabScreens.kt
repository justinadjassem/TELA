package com.tela.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.action_sign_out
import com.tela.app.resources.coming_soon
import com.tela.app.resources.settings_team
import com.tela.app.resources.tab_search
import com.tela.app.resources.tab_settings
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BackHeader
import com.tela.app.ui.Hairline
import com.tela.app.ui.LinkButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.tabBarClearance
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Écrans provisoires des onglets, remplacés à l'étape 10.

/** 25 Réglages (étape 10) ; pour l'instant, seulement la déconnexion. */
@Composable
fun SettingsTabScreen(onTeam: () -> Unit, onSignOut: () -> Unit) = TabPlaceholder(Res.string.tab_settings) {
    Spacer(Modifier.height(16.dp))
    // Équipe (étape 8b) ; le reste des réglages arrive à l'étape 10.
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onTeam).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            stringResource(Res.string.settings_team),
            modifier = Modifier.weight(1f),
            style = TelaTheme.typography.body17Medium.copy(color = TelaTheme.colors.textPrimary),
        )
        TelaIcon(TelaIcons.ChevronRight, TelaTheme.colors.textTertiary)
    }
    Hairline()
    Spacer(Modifier.height(16.dp))
    LinkButton(stringResource(Res.string.action_sign_out), onSignOut)
}

/** 06 Recherche (étape 10). */
@Composable
fun SearchScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(TelaTheme.colors.surface).systemBarsPadding().padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        BackHeader(stringResource(Res.string.tab_search), onBack)
        Spacer(Modifier.height(24.dp))
        BasicText(
            stringResource(Res.string.coming_soon),
            style = TelaTheme.typography.body15.copy(color = TelaTheme.colors.textSecondary),
        )
    }
}

@Composable
private fun TabPlaceholder(
    title: StringResource,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(TelaTheme.colors.surface)
            .statusBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = tabBarClearance()),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                stringResource(title),
                modifier = Modifier.weight(1f),
                style = TelaTheme.typography.title30.copy(color = TelaTheme.colors.textPrimary),
            )
            action?.invoke()
        }
        Spacer(Modifier.height(8.dp))
        BasicText(
            stringResource(Res.string.coming_soon),
            style = TelaTheme.typography.body15.copy(color = TelaTheme.colors.textSecondary),
        )
        content()
    }
}
