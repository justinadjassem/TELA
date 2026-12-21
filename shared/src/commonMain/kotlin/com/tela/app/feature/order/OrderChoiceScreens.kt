package com.tela.app.feature.order

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Client
import com.tela.app.data.Fabric
import com.tela.app.photos.LocalPhoto
import com.tela.app.resources.Res
import com.tela.app.resources.templates_add
import com.tela.app.resources.action_save
import com.tela.app.resources.order_client_group
import com.tela.app.resources.order_client_group_hint
import com.tela.app.resources.order_client_new
import com.tela.app.resources.order_client_new_hint
import com.tela.app.resources.order_client_none
import com.tela.app.resources.order_client_or
import com.tela.app.resources.order_client_recent
import com.tela.app.resources.order_client_search
import com.tela.app.resources.order_client_title
import com.tela.app.resources.order_fabric_client
import com.tela.app.resources.order_fabric_from_shop
import com.tela.app.resources.order_fabric_name_label
import com.tela.app.resources.order_fabric_name_placeholder
import com.tela.app.resources.order_fabric_no_photo
import com.tela.app.resources.order_fabric_photo
import com.tela.app.resources.order_fabric_provided
import com.tela.app.resources.order_fabric_sheet_title
import com.tela.app.resources.order_fabric_title
import com.tela.app.resources.order_fabric_type_name
import com.tela.app.resources.order_header
import com.tela.app.resources.order_model_count
import com.tela.app.resources.order_model_empty
import com.tela.app.resources.order_model_no_photo
import com.tela.app.resources.order_model_title
import com.tela.app.resources.order_next
import com.tela.app.resources.order_skip
import com.tela.app.resources.order_step_client
import com.tela.app.resources.order_step_count
import com.tela.app.resources.order_step_fabric
import com.tela.app.resources.order_step_model
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.TextInput
import com.tela.app.ui.ActionCard
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.Hairline
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Gabarit commun des étapes : en-tête « Nouvelle commande », « Tissu • 03/07 », Passer / Étape suivante. */
@Composable
internal fun OrderStepScaffold(
    step: Int,
    stepName: StringResource,
    title: String,
    onBack: () -> Unit,
    onNext: (() -> Unit)?,
    nextEnabled: Boolean = true,
    nextLabel: String = stringResource(Res.string.order_next),
    onSkip: (() -> Unit)? = null,
    scrollable: Boolean = true,
    bottomInsets: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    PageScaffold(
        title = title,
        onBack = onBack,
        headerTitle = stringResource(Res.string.order_header),
        breadcrumb = listOf(stringResource(stepName), stringResource(Res.string.order_step_count, step.toString().padStart(2, '0'))),
        scrollable = scrollable,
        bottomInsets = bottomInsets,
        bottomAction = if (onNext == null && onSkip == null) null else {
            {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    if (onSkip != null) SoftButton(stringResource(Res.string.order_skip), onSkip) else Spacer(Modifier.size(1.dp))
                    if (onNext != null) PrimaryButton(nextLabel, onNext, enabled = nextEnabled)
                }
            }
        },
        content = content,
    )
}

/** Bouton secondaire en pilule grise (« Passer », incréments). */
@Composable
internal fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    Box(
        modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(colors.neutral)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = TelaTheme.typography.body15Medium.copy(color = colors.textPrimary))
    }
}

// ---------------------------------------------------------------- 07 Pour qui (01/07)

@Composable
fun OrderClientScreen(
    state: NewOrderState,
    onQuery: (String) -> Unit,
    onSelect: (Client) -> Unit,
    onNewClient: () -> Unit,
    onGroupOrder: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    OrderStepScaffold(
        step = 1,
        stepName = Res.string.order_step_client,
        title = stringResource(Res.string.order_client_title),
        onBack = onBack,
        onNext = onNext,
        nextEnabled = state.client != null,
    ) {
        SearchPill(state.clientQuery, onQuery, stringResource(Res.string.order_client_search))
        val choices = state.clientChoices
        if (state.clientQuery.isBlank() && choices.isNotEmpty()) {
            SectionLabel(stringResource(Res.string.order_client_recent))
        }
        if (state.clientQuery.isNotBlank() && choices.isEmpty()) {
            BasicText(
                stringResource(Res.string.order_client_none),
                modifier = Modifier.padding(top = 16.dp),
                style = type.body15.copy(color = colors.textSecondary),
            )
        }
        choices.forEach { client ->
            val selected = client.id == state.client?.id
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.RadioButton) { onSelect(client) }
                    .semantics { this.selected = selected },
            ) {
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        BasicText(client.name, style = type.body15Medium.copy(color = colors.textPrimary))
                        if (client.phoneNumber.isNotEmpty()) {
                            BasicText(PhoneRules.display(client.phoneNumber), style = type.label13.copy(color = colors.textSecondary))
                        }
                    }
                    CheckCircle(selected)
                }
                Hairline()
            }
        }
        SectionLabel(stringResource(Res.string.order_client_or))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionCard(TelaIcons.Plus, stringResource(Res.string.order_client_new), stringResource(Res.string.order_client_new_hint), onNewClient)
            ActionCard(
                TelaIcons.Group,
                stringResource(Res.string.order_client_group),
                stringResource(Res.string.order_client_group_hint),
                onClick = onGroupOrder,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    BasicText(
        text,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
        style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary),
    )
}

@Composable
internal fun SearchPill(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    val style = TelaTheme.typography.body15
    TextInput(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        textStyle = style.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, capitalization = KeyboardCapitalization.Words),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(colors.neutral).padding(horizontal = 18.dp),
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
internal fun CheckCircle(checked: Boolean) {
    val colors = TelaTheme.colors
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .then(if (checked) Modifier.background(colors.accent) else Modifier.border(1.5.dp, colors.borderMedium, CircleShape)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) TelaIcon(TelaIcons.Check, colors.textOnAccent)
    }
}

// ---------------------------------------------------------------- 08 Modèle (02/07)

@Composable
fun OrderModelScreen(
    state: NewOrderState,
    onSelect: (String) -> Unit,
    onNewTemplate: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    val firstName = state.client?.name?.substringBefore(' ').orEmpty()
    OrderStepScaffold(
        step = 2,
        stepName = Res.string.order_step_model,
        title = stringResource(Res.string.order_model_title, firstName),
        onBack = onBack,
        onNext = onNext,
        nextEnabled = state.template != null,
    ) {
        if (state.templates.isEmpty()) {
            BasicText(stringResource(Res.string.order_model_empty), style = TelaTheme.typography.body15.copy(color = TelaTheme.colors.textSecondary))
        }
        PhotoGrid(state.templates) { template ->
            val selected = template.id == state.templateId
            PhotoCard(
                label = if (selected) stringResource(Res.string.order_model_count, template.name, template.measurementIds.size) else template.name,
                selected = selected,
                onClick = { onSelect(template.id) },
            ) {
                // Les photos des modèles viendront avec l'éditeur de gabarit.
                PhotoPlaceholder(TelaIcons.Hanger, stringResource(Res.string.order_model_no_photo))
            }
        }
        // Modèle absent de la liste : on crée le gabarit sans quitter la commande (patron seul).
        if (com.tela.app.data.Session.isOwner) {
            Spacer(Modifier.height(16.dp))
            SoftButton("+ " + stringResource(Res.string.templates_add), onNewTemplate)
        }
    }
}

/** Grille de deux colonnes. */
@Composable
internal fun <T> PhotoGrid(items: List<T>, cell: @Composable (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { Box(Modifier.weight(1f)) { cell(it) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * Case photo de la maquette : carré arrondi. Choisie, elle est cerclée de noir avec son
 * libellé dans un bandeau et une coche ; sinon le libellé est dessous.
 */
@Composable
internal fun PhotoCard(label: String, selected: Boolean, onClick: () -> Unit, photo: @Composable BoxScope.() -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.clickable(role = Role.RadioButton, onClick = onClick).semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .then(if (selected) Modifier.background(colors.inverse).padding(3.dp) else Modifier),
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(if (selected) 15.dp else 18.dp)).background(colors.neutral)) {
                photo()
                if (selected) {
                    Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) { CheckCircle(true) }
                }
            }
            if (selected) {
                BasicText(
                    label,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                    style = type.body15Medium.copy(color = colors.textInverse, textAlign = TextAlign.Center),
                )
            }
        }
        if (!selected) {
            BasicText(
                label,
                modifier = Modifier.padding(top = 8.dp),
                style = type.body15.copy(color = colors.textPrimary, textAlign = TextAlign.Center),
            )
        }
    }
}

@Composable
internal fun BoxScope.PhotoPlaceholder(icon: ImageVector, text: String) {
    val colors = TelaTheme.colors
    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
        TelaIcon(icon, colors.textSecondary)
        Spacer(Modifier.height(8.dp))
        BasicText(text, style = TelaTheme.typography.label13.copy(color = colors.textSecondary))
    }
}

// ---------------------------------------------------------------- 09 Tissu (03/07)

@Composable
fun OrderFabricScreen(
    state: NewOrderState,
    onTakePhoto: () -> Unit,
    onWithoutPhoto: () -> Unit,
    onSelect: (Fabric) -> Unit,
    onSheetName: (String) -> Unit,
    onSheetProvided: (Boolean) -> Unit,
    onSheetSave: () -> Unit,
    onSheetDismiss: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    val model = state.template?.name?.lowercase().orEmpty()
    Box(Modifier.fillMaxSize()) {
        OrderStepScaffold(
            step = 3,
            stepName = Res.string.order_step_fabric,
            title = stringResource(Res.string.order_fabric_title, model),
            onBack = onBack,
            onNext = onNext,
            nextEnabled = state.fabric != null,
            onSkip = onSkip,
        ) {
            // Première case : photographier le tissu (ou le saisir sans photo).
            val cells: List<Fabric?> = buildList {
                add(null)
                state.fabric?.let { if (state.fabricLibrary.none { f -> f.same(it) }) add(it) }
                addAll(state.fabricLibrary)
            }
            PhotoGrid(cells) { fabric ->
                if (fabric == null) {
                    PhotoCard(
                        label = stringResource(if (state.photosAvailable) Res.string.order_fabric_client else Res.string.order_fabric_type_name),
                        selected = false,
                        onClick = if (state.photosAvailable) onTakePhoto else onWithoutPhoto,
                    ) {
                        PhotoPlaceholder(
                            if (state.photosAvailable) TelaIcons.Camera else TelaIcons.Plus,
                            stringResource(if (state.photosAvailable) Res.string.order_fabric_photo else Res.string.order_fabric_no_photo),
                        )
                    }
                } else {
                    PhotoCard(fabric.name, selected = state.fabric?.same(fabric) == true, onClick = { onSelect(fabric) }) {
                        LocalPhoto(fabric.photo, Modifier.fillMaxSize()) {
                            PhotoPlaceholder(TelaIcons.Hanger, stringResource(Res.string.order_fabric_no_photo))
                        }
                    }
                }
            }
            if (state.photosAvailable) {
                Spacer(Modifier.height(16.dp))
                SoftButton(stringResource(Res.string.order_fabric_type_name), onWithoutPhoto)
            }
        }
        state.fabricSheet?.let { draft ->
            BottomSheet(stringResource(Res.string.order_fabric_sheet_title), onDismiss = onSheetDismiss) {
                if (draft.photo != null) {
                    LocalPhoto(draft.photo, Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)))
                    Spacer(Modifier.height(16.dp))
                }
                LabeledField(stringResource(Res.string.order_fabric_name_label)) {
                    LineTextField(
                        value = draft.name,
                        onValueChange = onSheetName,
                        placeholder = stringResource(Res.string.order_fabric_name_placeholder),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(stringResource(Res.string.order_fabric_provided), draft.providedByClient, onClick = { onSheetProvided(true) })
                    ChoiceChip(stringResource(Res.string.order_fabric_from_shop), !draft.providedByClient, onClick = { onSheetProvided(false) })
                }
                Spacer(Modifier.height(24.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    PrimaryButton(stringResource(Res.string.action_save), onSheetSave, enabled = draft.name.isNotBlank())
                }
            }
        }
    }
}

/** Même tissu : même photo, ou même nom s'il n'y a pas de photo. */
private fun Fabric.same(other: Fabric): Boolean =
    if (photo != null || other.photo != null) photo == other.photo else name.equals(other.name, ignoreCase = true)
