package com.tela.app.feature.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tela.app.data.BodyZone
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.Template
import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.Ids
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- 23 Gabarits

data class TemplateRow(val template: Template, val upper: Int, val lower: Int) {
    val total: Int get() = upper + lower
}

data class TemplatesState(val rows: List<TemplateRow>? = null, val catalogSize: Int = 0)

class TemplatesViewModel(catalog: CatalogRepository, prefs: com.tela.app.data.Preferences) : ViewModel() {
    init {
        // Étape « Vérifier vos gabarits » de « Bien démarrer » : faite dès la première visite.
        prefs.putBoolean(com.tela.app.data.Preferences.TEMPLATES_CHECKED, true)
    }

    val state: StateFlow<TemplatesState> =
        combine(catalog.observeTemplates(), catalog.observeMeasurements()) { templates, defs ->
            val zones = defs.associate { it.id to it.zone }
            TemplatesState(
                rows = templates.map { t ->
                    val known = t.measurementIds.mapNotNull(zones::get)
                    TemplateRow(t, upper = known.count { it == BodyZone.Upper }, lower = known.count { it == BodyZone.Lower })
                },
                catalogSize = defs.size,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TemplatesState())
}

// ---------------------------------------------------------------- 24 Éditeur de gabarit

/** Fiche « Ajouter / modifier une mesure » ; [id] null pour une nouvelle mesure. */
data class MeasurementDraft(
    val id: String? = null,
    val name: String = "",
    val code: String = "",
    val zone: BodyZone = BodyZone.Upper,
    val codeTouched: Boolean = false,
    val error: MeasurementDraftError? = null,
) {
    /** Partie du corps, sous un nom lisible depuis Swift (« zone » y est réservé). */
    val bodyZone: BodyZone get() = zone
}

enum class MeasurementDraftError { NameMissing, CodeMissing, CodeTaken }

data class TemplateEditorState(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    val name: String = "",
    val catalog: List<MeasurementDefinition> = emptyList(),
    val selected: Set<String> = emptySet(),
    val collapsed: Set<BodyZone> = emptySet(),
    val nameMissing: Boolean = false,
    val sheet: MeasurementDraft? = null,
    val confirmDelete: Boolean = false,
    /** Vrai une fois le gabarit enregistré ou supprimé : l'écran se ferme. */
    val done: Boolean = false,
    /** Gabarit enregistré (pour le choisir aussitôt dans une nouvelle commande). */
    val savedId: String? = null,
) {
    fun section(zone: BodyZone) = catalog.filter { it.zone == zone }
}

class TemplateEditorViewModel(
    private val templateId: String?,
    private val catalog: CatalogRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(TemplateEditorState())
    val state: StateFlow<TemplateEditorState> = _state.asStateFlow()

    private var existing: Template? = null
    private var templateCount = 0

    init {
        viewModelScope.launch {
            val templates = catalog.observeTemplates().first()
            templateCount = templates.size
            existing = templateId?.let { id -> templates.firstOrNull { it.id == id } }
            _state.update {
                it.copy(
                    loading = false,
                    isNew = existing == null,
                    name = existing?.name.orEmpty(),
                    selected = existing?.measurementIds.orEmpty().toSet(),
                )
            }
        }
        // Le catalogue reste à jour pendant l'édition (mesure ajoutée ou renommée).
        viewModelScope.launch {
            catalog.observeMeasurements().collect { defs -> _state.update { it.copy(catalog = defs) } }
        }
    }

    fun onNameChange(value: String) = _state.update { it.copy(name = value.take(40), nameMissing = false) }

    fun toggle(id: String) = _state.update {
        it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id)
    }

    fun toggleSection(zone: BodyZone) = _state.update {
        it.copy(collapsed = if (zone in it.collapsed) it.collapsed - zone else it.collapsed + zone)
    }

    fun save() {
        val s = _state.value
        val name = s.name.trim()
        if (name.isEmpty()) {
            _state.update { it.copy(nameMissing = true) }
            return
        }
        // Les mesures gardent l'ordre du catalogue : c'est l'ordre de la prise de mesures.
        val ids = s.catalog.filter { it.id in s.selected }.map { it.id }
        val template = existing?.copy(name = name, measurementIds = ids)
            ?: Template(id = Ids.newId(), name = name, measurementIds = ids, position = templateCount)
        catalog.saveTemplate(template)
        _state.update { it.copy(done = true, savedId = template.id) }
    }

    fun askDelete() = _state.update { it.copy(confirmDelete = true) }

    fun cancelDelete() = _state.update { it.copy(confirmDelete = false) }

    fun delete() {
        existing?.let { catalog.deleteTemplate(it.id) }
        _state.update { it.copy(confirmDelete = false, done = true) }
    }

    // Fiche mesure

    fun openNewMeasurement(zone: BodyZone = BodyZone.Upper) = _state.update { it.copy(sheet = MeasurementDraft(zone = zone)) }

    fun openMeasurement(def: MeasurementDefinition) = _state.update {
        it.copy(sheet = MeasurementDraft(def.id, def.name, def.code, def.zone, codeTouched = true))
    }

    fun closeSheet() = _state.update { it.copy(sheet = null) }

    fun onDraftName(value: String) = updateDraft {
        val name = value.take(40)
        // Tant que le tailleur n'a pas touché au code, on le propose d'après le nom.
        it.copy(name = name, code = if (it.codeTouched) it.code else com.tela.app.data.DefaultCatalog.initials(name))
    }

    fun onDraftCode(value: String) = updateDraft {
        it.copy(code = value.uppercase().filter { c -> c.isLetterOrDigit() }.take(4), codeTouched = true)
    }

    fun onDraftZone(zone: BodyZone) = updateDraft { it.copy(zone = zone) }

    private fun updateDraft(change: (MeasurementDraft) -> MeasurementDraft) = _state.update { s ->
        s.copy(sheet = s.sheet?.let { change(it).copy(error = null) })
    }

    fun saveDraft() {
        val s = _state.value
        val draft = s.sheet ?: return
        val name = draft.name.trim()
        val code = draft.code.trim()
        val error = when {
            name.isEmpty() -> MeasurementDraftError.NameMissing
            code.isEmpty() -> MeasurementDraftError.CodeMissing
            s.catalog.any { it.id != draft.id && it.code.equals(code, ignoreCase = true) } -> MeasurementDraftError.CodeTaken
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(sheet = draft.copy(error = error)) }
            return
        }
        val current = s.catalog.firstOrNull { it.id == draft.id }
        val def = current?.copy(name = name, code = code, zone = draft.zone, shortName = shortNameFor(current, name))
            ?: MeasurementDefinition(
                id = Ids.newId(),
                name = name,
                shortName = name,
                zone = draft.zone,
                position = (s.catalog.maxOfOrNull { it.position } ?: -1) + 1,
                code = code,
            )
        catalog.saveMeasurement(def)
        // Une nouvelle mesure est cochée d'office dans le gabarit en cours.
        _state.update {
            it.copy(
                sheet = null,
                selected = if (current == null) it.selected + def.id else it.selected,
                catalog = (it.catalog.filter { d -> d.id != def.id } + def).sortedBy { d -> d.position },
            )
        }
    }

    /** Le nom court suit le nom tant qu'il n'avait pas été personnalisé. */
    private fun shortNameFor(current: MeasurementDefinition, newName: String): String =
        if (current.shortName == current.name) newName else current.shortName
}
