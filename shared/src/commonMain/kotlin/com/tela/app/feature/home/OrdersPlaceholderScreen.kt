package com.tela.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.action_sign_out
import com.tela.app.resources.orders_title
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.LinkButton
import org.jetbrains.compose.resources.stringResource

/** Écran provisoire affiché après la connexion, en attendant « 04 Commandes ». */
@Composable
fun OrdersPlaceholderScreen(onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize().background(TelaTheme.colors.surface).systemBarsPadding().padding(24.dp)) {
        BasicText(
            stringResource(Res.string.orders_title),
            style = TelaTheme.typography.title30.copy(color = TelaTheme.colors.textPrimary),
        )
        Spacer(Modifier.height(16.dp))
        LinkButton(stringResource(Res.string.action_sign_out), onSignOut)
    }
}
