package com.tela.app.feature.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.data.BodyZone
import com.tela.app.data.MeasurementDefinition
import com.tela.app.resources.Res
import com.tela.app.resources.action_cancel
import com.tela.app.resources.action_delete
import com.tela.app.resources.action_save
import com.tela.app.resources.measure_code_label
import com.tela.app.resources.measure_code_placeholder
import com.tela.app.resources.measure_edit_title
import com.tela.app.resources.measure_error_code
import com.tela.app.resources.measure_error_code_taken
import com.tela.app.resources.measure_error_name
import com.tela.app.resources.measure_name_label
import com.tela.app.resources.measure_name_placeholder
import com.tela.app.resources.measure_new_title
import com.tela.app.resources.measure_zone_label
import com.tela.app.resources.tab_templates
import com.tela.app.resources.template_add_measurement
import com.tela.app.resources.template_count
import com.tela.app.resources.template_delete
import com.tela.app.resources.template_delete_body
import com.tela.app.resources.template_delete_title
import com.tela.app.resources.template_edit_code
import com.tela.app.resources.template_name_missing
import com.tela.app.resources.template_name_placeholder
import com.tela.app.resources.template_step
import com.tela.app.resources.templates_add
import com.tela.app.resources.templates_empty
import com.tela.app.resources.templates_lower
import com.tela.app.resources.templates_none
import com.tela.app.resources.templates_subtitle
import com.tela.app.resources.templates_upper
import com.tela.app.resources.zone_collapse
import com.tela.app.resources.zone_count
import com.tela.app.resources.zone_expand
import com.tela.app.resources.zone_lower
import com.tela.app.resources.zone_upper
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.FilledIconButton
import com.tela.app.ui.Hairline
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.LinkButton
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.tabBarClearance
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** 23 Gabarits */
@Composable
fun TemplatesScreen(
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    viewModel: TemplatesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxSize().background(colors.surface).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                stringResource(Res.string.tab_templates),
                modifier = Modifier.weight(1f),
                style = type.title30.copy(color = colors.textPrimary),
            )
            FilledIconButton(TelaIcons.Plus, stringResource(Res.string.templates_add), onAdd)
        }
        if (state.catalogSize > 0) {
            BasicText(
                stringResource(Res.string.templates_subtitle, state.catalogSize),
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 8.dp),
                style = type.label13.copy(color = colors.textSecondary),
            )
        }
        val rows = state.rows ?: return
        if (rows.isEmpty()) {
            BasicText(
                stringResource(Res.string.templates_empty),
                modifier = Modifier.padding(24.dp),
                style = type.body15.copy(color = colors.textSecondary),
            )
            return
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = tabBarClearance()),
        ) {
            items(rows, key = { it.template.id }) { row ->
                Column(Modifier.fillMaxWidth().clickable { onOpen(row.template.id) }) {
                    Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            BasicText(row.template.name, style = type.body17Medium.copy(color = colors.textPrimary))
                            BasicText(zoneSummary(row), style = type.label13.copy(color = colors.textSecondary))
                        }
                        BasicText(row.total.toString(), style = type.value28.copy(color = colors.textPrimary))
                    }
                    Hairline()
                }
            }
        }
    }
}

@Composable
private fun zoneSummary(row: TemplateRow): String {
    val parts = buildList {
        if (row.upper > 0) add(stringResource(Res.string.templates_upper, row.upper))
        if (row.lower > 0) add(stringResource(Res.string.templates_lower, row.lower))
    }
    return if (parts.isEmpty()) stringResource(Res.string.templates_none) else parts.joinToString(" · ")
}

/** 24 Éditeur de gabarit (création si [TemplateEditorViewModel] n'a pas de gabarit). */
@Composable
fun TemplateEditorScreen(viewModel: TemplateEditorViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onClose() }
    if (state.loading) return
    val colors = TelaTheme.colors
    val type = TelaTheme.typography

    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = state.name,
            onBack = onClose,
            breadcrumb = listOf(
                stringResource(Res.string.template_step),
                stringResource(Res.string.template_count, state.selected.size, state.catalog.size),
            ),
            headerAction = { LinkButton(stringResource(Res.string.action_save), viewModel::save) },
            bottomAlignment = Alignment.CenterStart,
            bottomAction = {
                AddMeasurementButton(onClick = { viewModel.openNewMeasurement() })
            },
            titleContent = {
                TitleField(state.name, viewModel::onNameChange)
                if (state.nameMissing) {
                    BasicText(
                        stringResource(Res.string.template_name_missing),
                        modifier = Modifier.padding(top = 6.dp),
                        style = type.label13.copy(color = colors.textAccent),
                    )
                }
            },
        ) {
            BodyZone.entries.forEachIndexed { index, zone ->
                if (index > 0) Spacer(Modifier.height(20.dp))
                ZoneSection(
                    zone = zone,
                    measurements = state.section(zone),
                    selected = state.selected,
                    collapsed = zone in state.collapsed,
                    onToggleSection = { viewModel.toggleSection(zone) },
                    onToggle = viewModel::toggle,
                    onEdit = viewModel::openMeasurement,
                )
            }
            if (!state.isNew) {
                Spacer(Modifier.height(24.dp))
                LinkButton(stringResource(Res.string.template_delete), viewModel::askDelete)
            }
        }

        state.sheet?.let { draft ->
            MeasurementSheet(
                draft = draft,
                onName = viewModel::onDraftName,
                onCode = viewModel::onDraftCode,
                onZone = viewModel::onDraftZone,
                onSave = viewModel::saveDraft,
                onDismiss = viewModel::closeSheet,
            )
        }
        if (state.confirmDelete) {
            BottomSheet(
                title = stringResource(Res.string.template_delete_title, state.name),
                onDismiss = viewModel::cancelDelete,
            ) {
                BasicText(stringResource(Res.string.template_delete_body), style = type.body15.copy(color = colors.textSecondary))
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    LinkButton(stringResource(Res.string.action_cancel), viewModel::cancelDelete)
                    PrimaryButton(stringResource(Res.string.action_delete), viewModel::delete)
                }
            }
        }
    }
}

@Composable
private fun TitleField(value: String, onValueChange: (String) -> Unit) {
    val colors = TelaTheme.colors
    val style = TelaTheme.typography.title30
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) BasicText(stringResource(Res.string.template_name_placeholder), style = style.copy(color = colors.track))
                inner()
            }
        },
    )
}

/**
 * Section repliable : en-tête « Haut du corps · 6 sur 10 » avec chevron, filet, puis les
 * mesures de la zone.
 */
@Composable
private fun ZoneSection(
    zone: BodyZone,
    measurements: List<MeasurementDefinition>,
    selected: Set<String>,
    collapsed: Boolean,
    onToggleSection: () -> Unit,
    onToggle: (String) -> Unit,
    onEdit: (MeasurementDefinition) -> Unit,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val title = stringResource(zone.label())
    val actionLabel = stringResource(if (collapsed) Res.string.zone_expand else Res.string.zone_collapse)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onToggleSection)
            .semantics { stateDescription = actionLabel }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(title, modifier = Modifier.weight(1f), style = type.body15Medium.copy(color = colors.textPrimary))
        BasicText(
            stringResource(Res.string.zone_count, measurements.count { it.id in selected }, measurements.size),
            style = type.label13.copy(color = colors.textSecondary),
        )
        Spacer(Modifier.width(8.dp))
        TelaIcon(TelaIcons.ChevronRight, colors.textSecondary, Modifier.rotate(if (collapsed) 0f else 90f))
    }
    Box(Modifier.fillMaxWidth().height(1.5.dp).background(colors.borderSubtle))
    if (collapsed) return
    measurements.forEach { def ->
        MeasurementToggleRow(def, def.id in selected, onToggle = { onToggle(def.id) }, onEdit = { onEdit(def) })
    }
}

private fun BodyZone.label(): StringResource = when (this) {
    BodyZone.Upper -> Res.string.zone_upper
    BodyZone.Lower -> Res.string.zone_lower
}

@Composable
private fun MeasurementToggleRow(def: MeasurementDefinition, checked: Boolean, onToggle: () -> Unit, onEdit: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Checkbox, onClick = onToggle).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                def.name,
                modifier = Modifier.weight(1f),
                style = type.body15.copy(color = if (checked) colors.textPrimary else colors.textSecondary),
            )
            // Le code est aussi le bouton de modification de la mesure.
            val editLabel = stringResource(Res.string.template_edit_code, def.name)
            Box(
                Modifier
                    .padding(horizontal = 10.dp)
                    .clip(CircleShape)
                    .background(colors.neutral)
                    .clickable(role = Role.Button, onClick = onEdit)
                    .semantics { contentDescription = editLabel }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                BasicText(def.code, style = type.label12Strong.copy(color = colors.textSecondary))
            }
            CheckMark(checked)
        }
        Hairline()
    }
}

@Composable
private fun CheckMark(checked: Boolean) {
    val colors = TelaTheme.colors
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .then(if (checked) Modifier.background(colors.accent) else Modifier.border(1.5.dp, colors.borderMedium, CircleShape)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) TelaIcon(TelaIcons.Check, colors.textOnAccent)
    }
}

@Composable
private fun AddMeasurementButton(onClick: () -> Unit) {
    val colors = TelaTheme.colors
    Row(
        Modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(colors.neutral)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TelaIcon(TelaIcons.Plus, colors.textPrimary)
        BasicText(stringResource(Res.string.template_add_measurement), style = TelaTheme.typography.body15Medium.copy(color = colors.textPrimary))
    }
}

/** Feuille « Nouvelle mesure » / « Modifier la mesure » : nom, code et partie du corps. */
@Composable
private fun MeasurementSheet(
    draft: MeasurementDraft,
    onName: (String) -> Unit,
    onCode: (String) -> Unit,
    onZone: (BodyZone) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = TelaTheme.colors
    BottomSheet(
        title = stringResource(if (draft.id == null) Res.string.measure_new_title else Res.string.measure_edit_title),
        onDismiss = onDismiss,
    ) {
        LabeledField(stringResource(Res.string.measure_name_label)) {
            LineTextField(
                value = draft.name,
                onValueChange = onName,
                placeholder = stringResource(Res.string.measure_name_placeholder),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            )
        }
        Spacer(Modifier.height(20.dp))
        LabeledField(stringResource(Res.string.measure_code_label)) {
            LineTextField(
                value = draft.code,
                onValueChange = onCode,
                placeholder = stringResource(Res.string.measure_code_placeholder),
                modifier = Modifier.width(140.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
            )
        }
        Spacer(Modifier.height(20.dp))
        LabeledField(stringResource(Res.string.measure_zone_label)) {
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyZone.entries.forEach { zone ->
                    ChoiceChip(stringResource(zone.label()), draft.zone == zone, onClick = { onZone(zone) })
                }
            }
        }
        draft.error?.let { error ->
            BasicText(
                stringResource(
                    when (error) {
                        MeasurementDraftError.NameMissing -> Res.string.measure_error_name
                        MeasurementDraftError.CodeMissing -> Res.string.measure_error_code
                        MeasurementDraftError.CodeTaken -> Res.string.measure_error_code_taken
                    }
                ),
                modifier = Modifier.padding(top = 16.dp),
                style = TelaTheme.typography.label13.copy(color = colors.textAccent),
            )
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            PrimaryButton(stringResource(Res.string.action_save), onSave)
        }
    }
}
