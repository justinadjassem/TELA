package com.tela.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.action_sign_out
import com.tela.app.resources.coming_soon
import com.tela.app.resources.tab_clients
import com.tela.app.resources.tab_orders
import com.tela.app.resources.tab_search
import com.tela.app.resources.tab_settings
import com.tela.app.resources.tab_templates
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BackHeader
import com.tela.app.ui.LinkButton
import com.tela.app.ui.tabBarClearance
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Écrans provisoires des onglets, remplacés au fil des étapes 5, 6, 8 et 10.

/** 04 Commandes (étape 8). */
@Composable
fun OrdersTabScreen() = TabPlaceholder(Res.string.tab_orders)

/** 19 Clients (étape 5). */
@Composable
fun ClientsTabScreen() = TabPlaceholder(Res.string.tab_clients)

/** 23 Gabarits (étape 6). */
@Composable
fun TemplatesTabScreen() = TabPlaceholder(Res.string.tab_templates)

/** 25 Réglages (étape 10) ; pour l'instant, seulement la déconnexion. */
@Composable
fun SettingsTabScreen(onSignOut: () -> Unit) = TabPlaceholder(Res.string.tab_settings) {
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
private fun TabPlaceholder(title: StringResource, content: @Composable ColumnScope.() -> Unit = {}) {
    Column(
        Modifier
            .fillMaxSize()
            .background(TelaTheme.colors.surface)
            .statusBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = tabBarClearance()),
    ) {
        BasicText(
            stringResource(title),
            style = TelaTheme.typography.title30.copy(color = TelaTheme.colors.textPrimary),
        )
        Spacer(Modifier.height(8.dp))
        BasicText(
            stringResource(Res.string.coming_soon),
            style = TelaTheme.typography.body15.copy(color = TelaTheme.colors.textSecondary),
        )
        content()
    }
}
