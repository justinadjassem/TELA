package com.tela.app.feature.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tela.app.auth.PhoneRules
import com.tela.app.resources.Res
import com.tela.app.resources.code_edit_number
import com.tela.app.resources.code_resend
import com.tela.app.resources.code_resend_in
import com.tela.app.resources.code_sent_to
import com.tela.app.resources.code_title
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.LinkButton
import org.jetbrains.compose.resources.stringResource

/** 03 Code SMS */
@Composable
fun CodeScreen(
    state: SignInState,
    onCodeChange: (String) -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    SignInScaffold(title = stringResource(Res.string.code_title), onBack = onBack) {
        BasicTextField(
            value = state.code,
            onValueChange = onCodeChange,
            modifier = Modifier.fillMaxWidth().focusRequester(focus).alpha(if (state.busy) 0.5f else 1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.Transparent),
            decorationBox = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(PhoneRules.CODE_LENGTH) { index ->
                        CodeBox(
                            digit = state.code.getOrNull(index),
                            active = index == state.code.length,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
        )
        Spacer(Modifier.height(24.dp))
        BasicText(
            stringResource(Res.string.code_sent_to, PhoneRules.formatInternational(state.phoneDigits)),
            style = type.body15.copy(color = colors.textSecondary),
        )
        AuthErrorText(state.error, Modifier.padding(top = 12.dp))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (state.resendInSeconds > 0) {
                BasicText(
                    stringResource(Res.string.code_resend_in, formatCountdown(state.resendInSeconds)),
                    style = type.label13.copy(color = colors.textTertiary),
                )
            } else {
                LinkButton(stringResource(Res.string.code_resend), onResend, enabled = !state.busy)
            }
            LinkButton(stringResource(Res.string.code_edit_number), onBack)
        }
    }
}

/** Case code : un chiffre par case, la case en cours est cerclée. */
@Composable
private fun CodeBox(digit: Char?, active: Boolean, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(shape)
            .background(colors.neutral)
            .then(if (active) Modifier.border(1.5.dp, colors.inverse, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (digit != null) {
            BasicText(digit.toString(), style = TelaTheme.typography.input24.copy(color = colors.textPrimary))
        }
    }
}

private fun formatCountdown(seconds: Int): String =
    "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
