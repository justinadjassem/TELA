package com.tela.app.feature.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tela.app.auth.AuthResult
import com.tela.app.resources.Res
import com.tela.app.resources.error_code_invalid
import com.tela.app.resources.error_generic
import com.tela.app.resources.error_network
import com.tela.app.resources.error_phone_invalid
import com.tela.app.resources.error_app_not_verified
import com.tela.app.resources.error_sms_unavailable
import com.tela.app.resources.error_google_unavailable
import com.tela.app.resources.error_too_many
import com.tela.app.resources.signin_header
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BackHeader
import org.jetbrains.compose.resources.stringResource

/** Gabarit commun aux écrans d'étape : en-tête retour, titre, contenu, action en bas à droite. */
@Composable
internal fun SignInScaffold(
    title: String,
    onBack: () -> Unit,
    bottomAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(TelaTheme.colors.surface)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        BackHeader(stringResource(Res.string.signin_header), onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(16.dp))
            BasicText(title, style = TelaTheme.typography.title30.copy(color = TelaTheme.colors.textPrimary))
            Spacer(Modifier.height(24.dp))
            content()
        }
        if (bottomAction != null) {
            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.CenterEnd) {
                bottomAction()
            }
        }
    }
}

@Composable
internal fun AuthErrorText(error: AuthResult?, modifier: Modifier = Modifier) {
    val message = when (error) {
        null, AuthResult.Success, AuthResult.Cancelled -> return
        AuthResult.InvalidCode -> stringResource(Res.string.error_code_invalid)
        AuthResult.InvalidPhoneNumber -> stringResource(Res.string.error_phone_invalid)
        AuthResult.TooManyRequests -> stringResource(Res.string.error_too_many)
        AuthResult.NetworkError -> stringResource(Res.string.error_network)
        AuthResult.SmsUnavailable -> stringResource(Res.string.error_sms_unavailable)
        AuthResult.AppNotVerified -> stringResource(Res.string.error_app_not_verified)
        AuthResult.NoGoogleAccount -> stringResource(Res.string.error_google_unavailable)
        AuthResult.UnknownError -> stringResource(Res.string.error_generic)
    }
    BasicText(message, modifier, style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textPrimary))
}
