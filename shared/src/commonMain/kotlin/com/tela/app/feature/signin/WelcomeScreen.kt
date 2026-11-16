package com.tela.app.feature.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.tela.app.resources.Res
import com.tela.app.resources.app_name
import com.tela.app.resources.welcome_continue_apple
import com.tela.app.resources.welcome_continue_google
import com.tela.app.resources.welcome_continue_phone
import com.tela.app.resources.welcome_legal
import com.tela.app.resources.welcome_tagline
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.AccentButton
import com.tela.app.ui.LinkButton
import org.jetbrains.compose.resources.stringResource

/** 01 Connexion */
@Composable
fun WelcomeScreen(onContinueWithPhone: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    // TODO: remplacer ce fond par la photo de pagne de la maquette (page Assets du fichier Figma).
    Box(Modifier.fillMaxSize().background(colors.accent)) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.54f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(colors.surface)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp),
        ) {
            BasicText(
                stringResource(Res.string.app_name),
                style = type.label12Strong.copy(color = colors.textPrimary, letterSpacing = 0.14.em),
            )
            Spacer(Modifier.height(10.dp))
            BasicText(
                stringResource(Res.string.welcome_tagline),
                style = type.title30.copy(color = colors.textPrimary),
            )
            Spacer(Modifier.height(28.dp))
            AccentButton(stringResource(Res.string.welcome_continue_phone), onContinueWithPhone)
            Spacer(Modifier.height(10.dp))
            // Google et Apple ne sont pas encore branchés : affichés inactifs.
            LinkButton(
                stringResource(Res.string.welcome_continue_google),
                onClick = {},
                enabled = false,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            LinkButton(
                stringResource(Res.string.welcome_continue_apple),
                onClick = {},
                enabled = false,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.weight(1f))
            BasicText(
                stringResource(Res.string.welcome_legal),
                style = type.label12.copy(color = colors.textTertiary, lineHeight = type.label13.lineHeight),
            )
        }
    }
}
