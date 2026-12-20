package com.tela.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.data.MeasureUnit
import com.tela.app.data.PadIncrements
import com.tela.app.data.Workshop
import com.tela.app.data.repository.WorkshopRepository
import com.tela.app.data.store.DocumentStore
import com.tela.app.data.store.SyncStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Résultat du dernier « Synchroniser maintenant ». */
enum class SyncOutcome { Running, Done, Failed }

/** Feuille ouverte sur l'écran des réglages. */
enum class SettingsSheet { Unit, Increments, ConfirmSignOut, SignOutBlocked }

data class SettingsState(
    val workshop: Workshop? = null,
    val sync: SyncStatus = SyncStatus(online = null),
    val outcome: SyncOutcome? = null,
    val sheet: SettingsSheet? = null,
)

private data class SettingsUi(val outcome: SyncOutcome? = null, val sheet: SettingsSheet? = null)

/** 25 Réglages. */
class SettingsViewModel(private val workshops: WorkshopRepository, private val store: DocumentStore) : ViewModel() {
    private val ui = MutableStateFlow(SettingsUi())

    val state: StateFlow<SettingsState> = combine(workshops.observeWorkshop(), store.syncStatus, ui) { w, sync, u ->
        // Un échec ne reste affiché que tant que quelque chose attend ; « Tout est envoyé » disparaît
        // dès qu'une nouvelle modification attend.
        val upToDate = sync.pendingWrites == 0 && sync.online == true
        val outcome = when (u.outcome) {
            SyncOutcome.Failed -> u.outcome.takeUnless { upToDate }
            SyncOutcome.Done -> u.outcome.takeIf { sync.pendingWrites == 0 }
            else -> u.outcome
        }
        SettingsState(workshop = w, sync = sync, outcome = outcome, sheet = u.sheet)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    fun openUnit() = ui.update { it.copy(sheet = SettingsSheet.Unit) }

    fun openIncrements() = ui.update { it.copy(sheet = SettingsSheet.Increments) }

    /** Changer d'unité remet les incréments par défaut de la nouvelle unité. */
    fun selectUnit(unit: MeasureUnit) {
        state.value.workshop?.takeIf { it.unit != unit }?.let {
            workshops.saveWorkshop(it.copy(unit = unit, padIncrements = PadIncrements.defaultFor(unit)))
        }
        closeSheet()
    }

    fun closeSheet() = ui.update { it.copy(sheet = null) }

    fun selectIncrements(increments: PadIncrements) {
        state.value.workshop?.let { workshops.saveWorkshop(it.copy(padIncrements = increments)) }
        closeSheet()
    }

    fun syncNow() {
        if (ui.value.outcome == SyncOutcome.Running) return
        ui.update { it.copy(outcome = SyncOutcome.Running) }
        viewModelScope.launch {
            val ok = store.syncNow()
            ui.update { it.copy(outcome = if (ok) SyncOutcome.Done else SyncOutcome.Failed) }
        }
    }

    /** Déconnexion refusée tant que des modifications n'ont pas atteint le serveur. */
    fun requestSignOut() {
        val blocked = state.value.sync.pendingWrites > 0
        ui.update { it.copy(sheet = if (blocked) SettingsSheet.SignOutBlocked else SettingsSheet.ConfirmSignOut) }
    }
}

data class ProfileState(val name: String = "", val phoneNumber: String = "", val loaded: Boolean = false) {
    val canSave: Boolean get() = loaded && name.isNotBlank()
}

/** Profil : nom modifiable, numéro de connexion en lecture seule. */
class ProfileViewModel(private val workshops: WorkshopRepository) : ViewModel() {
    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state
    private var workshop: Workshop? = null

    init {
        viewModelScope.launch {
            val w = workshops.observeWorkshop().first { it != null } ?: return@launch
            workshop = w
            _state.value = ProfileState(name = w.ownerName, phoneNumber = w.phoneNumber, loaded = true)
        }
    }

    fun onName(name: String) = _state.update { it.copy(name = name) }

    /** Vrai si le nom a été enregistré. */
    fun save(): Boolean {
        val name = _state.value.name.trim().replace(Regex("\\s+"), " ")
        val w = workshop
        if (name.isEmpty() || w == null) return false
        // Écriture immédiate (sans coroutine) : l'écran se ferme juste après.
        workshops.saveWorkshop(w.copy(ownerName = name))
        return true
    }
}
