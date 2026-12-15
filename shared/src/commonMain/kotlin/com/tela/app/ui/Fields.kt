package com.tela.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.tela.app.auth.PhoneRules
import com.tela.app.theme.TelaTheme

/** Libellé au-dessus d'un champ. */
@Composable
fun LabeledField(label: String, modifier: Modifier = Modifier, field: @Composable () -> Unit) {
    Column(modifier) {
        BasicText(label, style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary))
        Spacer(Modifier.height(4.dp))
        field()
    }
}

/**
 * Champ « Saisie » de la maquette : grand texte posé sur un filet, qui fonce quand le champ
 * a le focus.
 */
@Composable
fun LineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = TelaTheme.typography.input24,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = TelaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = textStyle.copy(color = colors.textPrimary),
        singleLine = true,
        cursorBrush = SolidColor(colors.accent),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interaction,
        decorationBox = { inner ->
            Column {
                Row(
                    Modifier.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leading?.invoke()
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) BasicText(placeholder, style = textStyle.copy(color = colors.track))
                        inner()
                    }
                    trailing?.invoke()
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (focused) 1.5.dp else 1.dp)
                        .background(if (focused) colors.borderStrong else colors.hairline)
                )
            }
        },
    )
}

/** Numéro togolais : préfixe +228 grisé, puis 8 chiffres affichés par paires. */
@Composable
fun PhoneTextField(
    digits: String,
    onDigitsChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    LineTextField(
        value = digits,
        onValueChange = { onDigitsChange(it.filter(Char::isDigit).take(PhoneRules.NATIONAL_LENGTH)) },
        placeholder = placeholder,
        modifier = modifier,
        visualTransformation = PairsTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = imeAction),
        keyboardActions = keyboardActions,
        leading = {
            BasicText(
                PhoneRules.COUNTRY_PREFIX,
                style = TelaTheme.typography.input24.copy(color = TelaTheme.colors.textTertiary),
            )
        },
    )
}

/** Affiche les chiffres par paires : 90000000 → 90 00 00 00. */
object PairsTransformation : VisualTransformation {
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
