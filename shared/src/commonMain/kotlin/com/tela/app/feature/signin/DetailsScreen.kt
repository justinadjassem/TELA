package com.tela.app.feature.signin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.tela.app.auth.PhoneRules
import com.tela.app.resources.Res
import com.tela.app.resources.details_name_label
import com.tela.app.resources.details_name_placeholder
import com.tela.app.resources.details_phone_label
import com.tela.app.resources.details_phone_placeholder
import com.tela.app.resources.details_submit
import com.tela.app.resources.details_tip
import com.tela.app.resources.details_title
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TipCard
import org.jetbrains.compose.resources.stringResource

/** 02 Vos coordonnées */
@Composable
fun DetailsScreen(
    state: SignInState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    SignInScaffold(
        title = stringResource(Res.string.details_title),
        onBack = onBack,
        bottomAction = {
            PrimaryButton(stringResource(Res.string.details_submit), onSubmit, enabled = state.canRequestCode)
        },
    ) {
        LabeledField(stringResource(Res.string.details_name_label)) {
            LineTextField(
                value = state.name,
                onValueChange = onNameChange,
                placeholder = stringResource(Res.string.details_name_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )
        }
        Spacer(Modifier.height(28.dp))
        LabeledField(stringResource(Res.string.details_phone_label)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                BasicText(
                    PhoneRules.COUNTRY_PREFIX,
                    modifier = Modifier.padding(top = 4.dp),
                    style = TelaTheme.typography.input24.copy(color = TelaTheme.colors.textTertiary),
                )
                LineTextField(
                    value = state.phoneDigits,
                    onValueChange = onPhoneChange,
                    placeholder = stringResource(Res.string.details_phone_placeholder),
                    modifier = Modifier.weight(1f),
                    visualTransformation = PairsTransformation,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        TipCard(stringResource(Res.string.details_tip))
        AuthErrorText(state.error, Modifier.padding(top = 16.dp))
    }
}

@Composable
private fun LabeledField(label: String, field: @Composable () -> Unit) {
    Column {
        BasicText(label, style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary))
        Spacer(Modifier.height(4.dp))
        field()
    }
}

/** Champ « Saisie » de la maquette : grand texte posé sur un simple filet. */
@Composable
private fun LineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = TelaTheme.colors
    val style = TelaTheme.typography.input24
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = style.copy(color = colors.textPrimary),
        singleLine = true,
        cursorBrush = SolidColor(colors.accent),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Column {
                Box(Modifier.padding(vertical = 4.dp)) {
                    if (value.isEmpty()) {
                        BasicText(placeholder, style = style.copy(color = colors.track))
                    }
                    inner()
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
            }
        },
    )
}

/** Affiche les chiffres par paires : 90000000 → 90 00 00 00. */
private object PairsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val formatted = PhoneRules.formatNational(raw)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                (offset + (offset - 1).coerceAtLeast(0) / 2).coerceAtMost(formatted.length)

            override fun transformedToOriginal(offset: Int): Int =
                (offset - offset / 3).coerceAtMost(raw.length)
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}
