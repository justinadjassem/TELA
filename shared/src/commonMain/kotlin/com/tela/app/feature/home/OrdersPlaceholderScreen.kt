package com.tela.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.orders_title
import com.tela.app.theme.TelaTheme
import org.jetbrains.compose.resources.stringResource

/** Écran provisoire affiché après la connexion, en attendant « 04 Commandes ». */
@Composable
fun OrdersPlaceholderScreen() {
    Box(Modifier.fillMaxSize().background(TelaTheme.colors.surface).systemBarsPadding().padding(24.dp)) {
        BasicText(
            stringResource(Res.string.orders_title),
            style = TelaTheme.typography.title30.copy(color = TelaTheme.colors.textPrimary),
        )
    }
}
