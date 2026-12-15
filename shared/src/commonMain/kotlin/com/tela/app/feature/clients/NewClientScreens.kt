package com.tela.app.feature.clients

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.auth.PhoneRules
import com.tela.app.contacts.PhoneContact
import com.tela.app.resources.Res
import com.tela.app.resources.action_save
import com.tela.app.resources.contacts_already_client
import com.tela.app.resources.contacts_denied
import com.tela.app.resources.contacts_empty
import com.tela.app.resources.contacts_loading
import com.tela.app.resources.contacts_no_match
import com.tela.app.resources.contacts_retry
import com.tela.app.resources.contacts_search
import com.tela.app.resources.contacts_step
import com.tela.app.resources.contacts_title
import com.tela.app.resources.contacts_use
import com.tela.app.resources.details_name_label
import com.tela.app.resources.details_phone_placeholder
import com.tela.app.resources.new_client_import
import com.tela.app.resources.new_client_import_hint
import com.tela.app.resources.new_client_name_placeholder
import com.tela.app.resources.new_client_or_type
import com.tela.app.resources.new_client_phone_label
import com.tela.app.resources.new_client_step
import com.tela.app.resources.new_client_step_sheet
import com.tela.app.resources.new_client_title
import com.tela.app.resources.next_group
import com.tela.app.resources.next_group_hint
import com.tela.app.resources.next_measure
import com.tela.app.resources.next_measure_hint
import com.tela.app.resources.next_order
import com.tela.app.resources.next_order_hint
import com.tela.app.resources.next_title
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.ActionCard
import com.tela.app.ui.Hairline
import com.tela.app.ui.LabeledDivider
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.LinkButton
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PhoneTextField
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import org.jetbrains.compose.resources.stringResource

/**
 * 20 Nouveau client : saisie du nom et du numéro. La carte d'import mène à l'écran 21 ; au
 * retour, l'écran est pré-rempli et la carte disparaît.
 */
@Composable
fun NewClientScreen(
    viewModel: NewClientViewModel,
    headerTitle: String,
    onImportContacts: () -> Unit,
    onSaved: (clientId: String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedClientId) {
        state.savedClientId?.let {
            onSaved(it)
            viewModel.onNavigatedAfterSave()
        }
    }
    PageScaffold(
        title = stringResource(Res.string.new_client_title),
        onBack = onBack,
        headerTitle = headerTitle,
        breadcrumb = listOf(stringResource(Res.string.new_client_step), stringResource(Res.string.new_client_step_sheet)),
        bottomAction = {
            PrimaryButton(stringResource(Res.string.action_save), viewModel::save, enabled = state.canSave)
        },
    ) {
        if (state.importAvailable && !state.fromContact) {
            ActionCard(
                icon = TelaIcons.ContactBook,
                title = stringResource(Res.string.new_client_import),
                subtitle = stringResource(Res.string.new_client_import_hint),
                onClick = onImportContacts,
                showChevron = true,
            )
            Spacer(Modifier.height(24.dp))
            LabeledDivider(stringResource(Res.string.new_client_or_type))
            Spacer(Modifier.height(20.dp))
        }
        LabeledField(stringResource(Res.string.details_name_label)) {
            LineTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                placeholder = stringResource(Res.string.new_client_name_placeholder),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )
        }
        Spacer(Modifier.height(28.dp))
        LabeledField(stringResource(Res.string.new_client_phone_label)) {
            PhoneTextField(
                digits = state.phoneDigits,
                onDigitsChange = viewModel::onPhoneChange,
                placeholder = stringResource(Res.string.details_phone_placeholder),
                keyboardActions = KeyboardActions(onDone = { viewModel.save() }),
            )
        }
    }
}

/** 21 Depuis les contacts */
@Composable
fun ContactPickerScreen(
    viewModel: ContactPickerViewModel,
    headerTitle: String,
    onPicked: (PhoneContact) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    PageScaffold(
        title = stringResource(Res.string.contacts_title),
        onBack = onBack,
        headerTitle = headerTitle,
        breadcrumb = listOf(stringResource(Res.string.new_client_step), stringResource(Res.string.contacts_step)),
        scrollable = false,
        bottomAction = {
            PrimaryButton(
                stringResource(Res.string.contacts_use),
                onClick = { state.selected?.let(onPicked) },
                enabled = state.selected != null,
            )
        },
    ) {
        when {
            state.loading -> Message(stringResource(Res.string.contacts_loading))
            state.accessDenied -> {
                Message(stringResource(Res.string.contacts_denied))
                Spacer(Modifier.height(8.dp))
                LinkButton(stringResource(Res.string.contacts_retry), viewModel::load)
            }
            state.contacts.isEmpty() -> Message(stringResource(Res.string.contacts_empty))
            else -> {
                SearchField(state.query, viewModel::onQueryChange, stringResource(Res.string.contacts_search))
                Spacer(Modifier.height(12.dp))
                val visible = state.visible
                if (visible.isEmpty()) Message(stringResource(Res.string.contacts_no_match))
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    visible.forEachIndexed { index, row ->
                        val initial = row.contact.name.firstOrNull()?.uppercaseChar()
                        val previous = visible.getOrNull(index - 1)?.contact?.name?.firstOrNull()?.uppercaseChar()
                        if (index == 0 || initial != previous) {
                            item(key = "lettre-$index") {
                                BasicText(
                                    initial?.toString().orEmpty(),
                                    modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
                                    style = type.label13.copy(color = colors.textSecondary),
                                )
                            }
                        }
                        item(key = "contact-$index") {
                            ContactListRow(
                                row = row,
                                selected = row.contact == state.selected,
                                onClick = { viewModel.select(row.contact) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    BasicText(text, style = TelaTheme.typography.body15.copy(color = TelaTheme.colors.textSecondary))
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    val colors = TelaTheme.colors
    val style = TelaTheme.typography.body15
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(colors.neutral)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TelaIcon(TelaIcons.SearchSmall, colors.textSecondary)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) BasicText(placeholder, style = style.copy(color = colors.textTertiary))
                    inner()
                }
            }
        },
    )
}

@Composable
private fun ContactListRow(row: ContactRow, selected: Boolean, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val enabled = !row.alreadyClient
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected },
    ) {
        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).alpha(if (enabled) 1f else 0.6f)) {
                BasicText(row.contact.name, style = type.body15Medium.copy(color = colors.textPrimary))
                BasicText(
                    PhoneRules.display(row.contact.phoneNumber),
                    style = type.label13.copy(color = colors.textSecondary),
                )
            }
            if (row.alreadyClient) {
                BasicText(
                    stringResource(Res.string.contacts_already_client),
                    style = type.label13.copy(color = colors.textSecondary),
                )
            } else {
                RadioMark(selected)
            }
        }
        Hairline()
    }
}

/** Case ronde de l'écran 21 : vide, ou pleine avec une coche. */
@Composable
private fun RadioMark(selected: Boolean) {
    val colors = TelaTheme.colors
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .then(
                if (selected) Modifier.background(colors.accent)
                else Modifier.border(1.5.dp, colors.borderMedium, CircleShape)
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) TelaIcon(TelaIcons.Check, colors.textOnAccent)
    }
}

/** 20 Que voulez-vous faire ? (après l'enregistrement d'un nouveau client) */
@Composable
fun NextStepScreen(
    headerTitle: String,
    onTakeMeasurements: () -> Unit,
    onNewOrder: () -> Unit,
    onGroupOrder: () -> Unit,
    onBack: () -> Unit,
) {
    PageScaffold(
        title = stringResource(Res.string.next_title),
        onBack = onBack,
        headerTitle = headerTitle,
        breadcrumb = listOf(stringResource(Res.string.new_client_step), stringResource(Res.string.new_client_step_sheet)),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionCard(
                TelaIcons.Plus,
                stringResource(Res.string.next_measure),
                stringResource(Res.string.next_measure_hint),
                onTakeMeasurements,
            )
            ActionCard(
                TelaIcons.Group,
                stringResource(Res.string.next_order),
                stringResource(Res.string.next_order_hint),
                onNewOrder,
            )
            ActionCard(
                TelaIcons.Group,
                stringResource(Res.string.next_group),
                stringResource(Res.string.next_group_hint),
                onGroupOrder,
            )
        }
    }
}
