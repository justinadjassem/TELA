package com.tela.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Format
import com.tela.app.data.MeasureUnit
import com.tela.app.data.Access
import com.tela.app.data.Session
import com.tela.app.data.PadIncrements
import com.tela.app.data.store.SyncStatus
import com.tela.app.feature.order.CheckCircle
import com.tela.app.feature.order.SoftButton
import com.tela.app.resources.Res
import com.tela.app.resources.action_cancel
import com.tela.app.resources.action_save
import com.tela.app.resources.action_sign_out
import com.tela.app.resources.profile_name
import com.tela.app.resources.revoked_body
import com.tela.app.resources.revoked_title
import com.tela.app.resources.profile_phone
import com.tela.app.resources.profile_phone_note
import com.tela.app.resources.profile_title
import com.tela.app.resources.settings_increments
import com.tela.app.resources.settings_increments_hint
import com.tela.app.resources.settings_increments_value
import com.tela.app.resources.settings_measures
import com.tela.app.resources.settings_name_missing
import com.tela.app.resources.settings_offline_note
import com.tela.app.resources.settings_sync
import com.tela.app.resources.settings_team
import com.tela.app.resources.settings_staff_of
import com.tela.app.resources.settings_unit
import com.tela.app.resources.settings_unit_cm
import com.tela.app.resources.settings_unit_hint
import com.tela.app.resources.settings_unit_inch
import com.tela.app.resources.signout_blocked_body
import com.tela.app.resources.signout_blocked_title
import com.tela.app.resources.signout_confirm_body
import com.tela.app.resources.signout_confirm_title
import com.tela.app.resources.sync_checking
import com.tela.app.resources.sync_done
import com.tela.app.resources.sync_failed
import com.tela.app.resources.sync_last
import com.tela.app.resources.sync_last_day
import com.tela.app.resources.sync_never
import com.tela.app.resources.sync_now
import com.tela.app.resources.sync_offline
import com.tela.app.resources.sync_pending
import com.tela.app.resources.sync_running
import com.tela.app.resources.sync_up_to_date
import com.tela.app.resources.tab_settings
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.Dot
import com.tela.app.ui.Hairline
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.tabBarClearance
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.Instant

// ---------------------------------------------------------------- 25 Réglages

@Composable
fun SettingsScreen(
    onProfile: () -> Unit,
    onTeam: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Box(Modifier.fillMaxSize().background(colors.surface)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = tabBarClearance()),
        ) {
            BasicText(stringResource(Res.string.tab_settings), style = type.title30.copy(color = colors.textPrimary))
            Spacer(Modifier.height(20.dp))

            // Profil : le patron le modifie ; une personne de l'équipe voit son nom et son atelier.
            val workshop = state.workshop
            val staff = Session.access as? Access.Staff
            Row(
                Modifier.fillMaxWidth().clickable(enabled = staff == null, onClick = onProfile).padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    val name = (staff?.name ?: workshop?.ownerName)?.takeIf { it.isNotBlank() }
                    BasicText(
                        name ?: stringResource(Res.string.settings_name_missing),
                        style = type.input24.copy(color = if (name != null) colors.textPrimary else colors.textTertiary),
                    )
                    if (staff != null) {
                        BasicText(
                            stringResource(Res.string.settings_staff_of, workshop?.ownerName.orEmpty()),
                            style = type.body15.copy(color = colors.textSecondary),
                        )
                    } else {
                        val phone = workshop?.phoneNumber.orEmpty()
                        if (phone.isNotEmpty()) {
                            BasicText(PhoneRules.display(phone), style = type.body15.copy(color = colors.textSecondary))
                        }
                    }
                }
                if (staff == null) TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
            }
            Hairline()
            if (staff == null) SettingRow(stringResource(Res.string.settings_team), onClick = onTeam)

            // Mesures
            SectionLabel(stringResource(Res.string.settings_measures))
            val unit = workshop?.unit ?: MeasureUnit.Centimeter
            // Unité et incréments valent pour tout l'atelier : réglés par le patron.
            val owner = staff == null
            SettingRow(stringResource(Res.string.settings_unit), value = unit.label(), onClick = if (owner) viewModel::openUnit else null)
            val increments = workshop?.padIncrements ?: PadIncrements.defaultFor(unit)
            SettingRow(stringResource(Res.string.settings_increments), value = increments.label(), onClick = if (owner) viewModel::openIncrements else null)

            // Synchronisation
            SectionLabel(stringResource(Res.string.settings_sync))
            SyncRow(state.sync)
            Hairline()
            val running = state.outcome == SyncOutcome.Running
            Row(
                Modifier.fillMaxWidth().clickable(enabled = !running, onClick = viewModel::syncNow).padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    stringResource(if (running) Res.string.sync_running else Res.string.sync_now),
                    style = type.body17Medium.copy(color = if (running) colors.textSecondary else colors.textPrimary),
                )
            }
            Hairline()
            when (state.outcome) {
                SyncOutcome.Done -> Note(stringResource(Res.string.sync_done))
                SyncOutcome.Failed -> Note(stringResource(Res.string.sync_failed), strong = true)
                else -> Unit
            }
            Note(stringResource(Res.string.settings_offline_note))
            Spacer(Modifier.height(24.dp))
            SoftButton(stringResource(Res.string.action_sign_out), viewModel::requestSignOut)
        }

        when (state.sheet) {
            SettingsSheet.Unit -> BottomSheet(stringResource(Res.string.settings_unit), viewModel::closeSheet) {
                BasicText(stringResource(Res.string.settings_unit_hint), style = type.body15.copy(color = colors.textSecondary))
                Spacer(Modifier.height(8.dp))
                MeasureUnit.entries.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { viewModel.selectUnit(option) }.padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(option.label(), modifier = Modifier.weight(1f), style = type.body17Medium.copy(color = colors.textPrimary))
                        CheckCircle(option == (state.workshop?.unit ?: MeasureUnit.Centimeter))
                    }
                    Hairline()
                }
            }
            SettingsSheet.Increments -> BottomSheet(stringResource(Res.string.settings_increments), viewModel::closeSheet) {
                BasicText(stringResource(Res.string.settings_increments_hint), style = type.body15.copy(color = colors.textSecondary))
                Spacer(Modifier.height(8.dp))
                val unit = state.workshop?.unit ?: MeasureUnit.Centimeter
                PadIncrements.entries.filter { it.unit == unit }.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { viewModel.selectIncrements(option) }.padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(option.label(), modifier = Modifier.weight(1f), style = type.body17Medium.copy(color = colors.textPrimary))
                        CheckCircle(option == (state.workshop?.padIncrements ?: PadIncrements.defaultFor(unit)))
                    }
                    Hairline()
                }
            }
            SettingsSheet.ConfirmSignOut -> BottomSheet(stringResource(Res.string.signout_confirm_title), viewModel::closeSheet) {
                BasicText(stringResource(Res.string.signout_confirm_body), style = type.body15.copy(color = colors.textSecondary))
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SoftButton(stringResource(Res.string.action_cancel), viewModel::closeSheet)
                    PrimaryButton(stringResource(Res.string.action_sign_out), {
                        viewModel.closeSheet()
                        onSignOut()
                    })
                }
            }
            SettingsSheet.SignOutBlocked -> BottomSheet(stringResource(Res.string.signout_blocked_title), viewModel::closeSheet) {
                BasicText(stringResource(Res.string.signout_blocked_body), style = type.body15.copy(color = colors.textSecondary))
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SoftButton(stringResource(Res.string.action_cancel), viewModel::closeSheet)
                    PrimaryButton(stringResource(Res.string.sync_now), {
                        viewModel.closeSheet()
                        viewModel.syncNow()
                    })
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun PadIncrements.label(): String =
    stringResource(Res.string.settings_increments_value, Format.unitValue(small, unit), Format.unitValue(large, unit), Format.unitSymbol(unit))

@Composable
private fun MeasureUnit.label(): String =
    stringResource(if (this == MeasureUnit.Inch) Res.string.settings_unit_inch else Res.string.settings_unit_cm)

@Composable
private fun SectionLabel(text: String) {
    BasicText(
        text,
        modifier = Modifier.padding(top = 28.dp, bottom = 4.dp),
        style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary),
    )
}

/** Ligne de réglage : libellé, valeur à droite, chevron si elle s'ouvre. */
@Composable
private fun SettingRow(label: String, value: String? = null, onClick: (() -> Unit)? = null) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, modifier = Modifier.weight(1f), style = type.body17Medium.copy(color = colors.textPrimary))
        if (value != null) BasicText(value, style = type.body15.copy(color = colors.textSecondary))
        if (onClick != null) TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
    }
    Hairline()
}

/** « Tout est à jour · Dernière synchronisation à 14:32 », ou ce qui attend l'envoi. */
@Composable
private fun SyncRow(sync: SyncStatus) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val upToDate = sync.pendingWrites == 0 && sync.online == true
    val title = when {
        sync.pendingWrites > 0 -> pluralStringResource(Res.plurals.sync_pending, sync.pendingWrites, sync.pendingWrites)
        sync.online == false -> stringResource(Res.string.sync_offline)
        sync.online == null -> stringResource(Res.string.sync_checking)
        else -> stringResource(Res.string.sync_up_to_date)
    }
    val detail = buildList {
        if (sync.pendingWrites > 0 && sync.online == false) add(stringResource(Res.string.sync_offline))
        add(lastSyncText(sync.lastSyncedAt))
    }.joinToString(" · ")
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(if (upToDate) colors.accent else colors.neutral),
            contentAlignment = Alignment.Center,
        ) {
            if (upToDate) TelaIcon(TelaIcons.Check, colors.textOnAccent) else Dot(colors.statusNeutral)
        }
        Column(Modifier.weight(1f)) {
            BasicText(title, style = type.body17Medium.copy(color = colors.textPrimary))
            BasicText(detail, style = type.body15.copy(color = colors.textSecondary))
        }
    }
}

@Composable
private fun lastSyncText(millis: Long?): String {
    if (millis == null) return stringResource(Res.string.sync_never)
    val zone = TimeZone.currentSystemDefault()
    val at = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone)
    val time = "${at.hour.toString().padStart(2, '0')}:${at.minute.toString().padStart(2, '0')}"
    return if (at.date == Clock.System.todayIn(zone)) stringResource(Res.string.sync_last, time)
    else stringResource(Res.string.sync_last_day, Format.shortDate(at.date), time)
}

@Composable
private fun Note(text: String, strong: Boolean = false) {
    BasicText(
        text,
        modifier = Modifier.padding(top = 14.dp),
        style = TelaTheme.typography.body15.copy(color = if (strong) TelaTheme.colors.textPrimary else TelaTheme.colors.textSecondary),
    )
}

// ---------------------------------------------------------------- Profil

@Composable
fun ProfileScreen(viewModel: ProfileViewModel, onDone: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val save = { if (viewModel.save()) onDone() }
    PageScaffold(
        title = stringResource(Res.string.profile_title),
        onBack = onBack,
        bottomAction = { PrimaryButton(stringResource(Res.string.action_save), save, enabled = state.canSave) },
    ) {
        LabeledField(stringResource(Res.string.profile_name)) {
            LineTextField(
                value = state.name,
                onValueChange = viewModel::onName,
                placeholder = stringResource(Res.string.profile_name),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
            )
        }
        if (state.phoneNumber.isNotEmpty()) {
            Spacer(Modifier.height(28.dp))
            LabeledField(stringResource(Res.string.profile_phone)) {
                BasicText(PhoneRules.display(state.phoneNumber), style = type.input24.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.height(8.dp))
            BasicText(stringResource(Res.string.profile_phone_note), style = type.body15.copy(color = colors.textSecondary))
        }
    }
}

// ---------------------------------------------------------------- Accès retiré

@Composable
fun RevokedScreen(onSignOut: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(
        Modifier.fillMaxSize().background(colors.surface).statusBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(stringResource(Res.string.revoked_title), style = type.title30.copy(color = colors.textPrimary))
        Spacer(Modifier.height(12.dp))
        BasicText(stringResource(Res.string.revoked_body), style = type.body15.copy(color = colors.textSecondary))
        Spacer(Modifier.height(24.dp))
        PrimaryButton(stringResource(Res.string.action_sign_out), onSignOut)
    }
}
