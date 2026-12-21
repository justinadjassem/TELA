package com.tela.app.feature.signin

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.tela.app.resources.Res
import com.tela.app.resources.details_name_label
import com.tela.app.resources.details_name_placeholder
import com.tela.app.resources.details_phone_label
import com.tela.app.resources.details_phone_placeholder
import com.tela.app.resources.details_submit
import com.tela.app.resources.details_tip
import com.tela.app.resources.details_title
import com.tela.app.resources.name_submit
import com.tela.app.resources.name_tip
import com.tela.app.resources.name_title
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.PhoneTextField
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TipCard
import org.jetbrains.compose.resources.stringResource

/** 02 Votre numéro : le nom n'est demandé qu'à la première connexion, après le code. */
@Composable
fun DetailsScreen(
    state: SignInState,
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
        LabeledField(stringResource(Res.string.details_phone_label)) {
            PhoneTextField(
                digits = state.phoneDigits,
                onDigitsChange = onPhoneChange,
                placeholder = stringResource(Res.string.details_phone_placeholder),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            )
        }
        Spacer(Modifier.height(28.dp))
        TipCard(stringResource(Res.string.details_tip))
        AuthErrorText(state.error, Modifier.padding(top = 16.dp))
    }
}

/** Première connexion : « Comment vous appelez-vous ? », une seule fois, avant l'accueil. */
@Composable
fun NameScreen(state: SignInState, onNameChange: (String) -> Unit, onSubmit: () -> Unit, onBack: () -> Unit) {
    SignInScaffold(
        title = stringResource(Res.string.name_title),
        onBack = onBack,
        bottomAction = {
            PrimaryButton(stringResource(Res.string.name_submit), onSubmit, enabled = state.canSubmitName)
        },
    ) {
        LabeledField(stringResource(Res.string.details_name_label)) {
            LineTextField(
                value = state.name,
                onValueChange = onNameChange,
                placeholder = stringResource(Res.string.details_name_placeholder),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            )
        }
        Spacer(Modifier.height(28.dp))
        TipCard(stringResource(Res.string.name_tip))
    }
}
