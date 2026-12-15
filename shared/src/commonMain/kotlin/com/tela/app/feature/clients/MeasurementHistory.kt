package com.tela.app.feature.clients

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tela.app.data.Client
import com.tela.app.data.Format
import com.tela.app.data.MeasurementDefinition
import com.tela.app.data.MeasurementVersion
import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.resources.Res
import com.tela.app.resources.history_changes_none
import com.tela.app.resources.history_first
import com.tela.app.resources.history_from_order
import com.tela.app.resources.history_title
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.Hairline
import com.tela.app.ui.PageScaffold
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.jetbrains.compose.resources.stringResource

data class MeasurementHistoryState(
    val client: Client? = null,
    val versions: List<MeasurementVersion> = emptyList(),
    val catalog: List<MeasurementDefinition> = emptyList(),
)

class MeasurementHistoryViewModel(clientId: String, clients: ClientRepository, catalog: CatalogRepository) : ViewModel() {
    val state: StateFlow<MeasurementHistoryState> = combine(
        clients.observeClient(clientId),
        clients.observeVersions(clientId),
        catalog.observeMeasurements(),
    ) { client, versions, defs -> MeasurementHistoryState(client, versions, defs) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MeasurementHistoryState())
}

/** Ce qui a changé entre deux versions : « Poitrine 101 → 102 », « Cou 41 (nouvelle) ». */
internal fun describeChanges(version: MeasurementVersion, previous: MeasurementVersion?, catalog: List<MeasurementDefinition>): List<String> {
    val before = previous?.values.orEmpty()
    return catalog.mapNotNull { def ->
        val old = before[def.id]
        val new = version.values[def.id]
        when {
            new == null && old == null -> null
            old == null -> "${def.shortName} ${Format.measurement(new!!)}"
            new == null -> "${def.shortName} retirée"
            old != new -> "${def.shortName} ${Format.measurement(old)} → ${Format.measurement(new)}"
            else -> null
        }
    }
}

/** Historique des versions de mesures d'un client, la plus récente en haut. */
@Composable
fun MeasurementHistoryScreen(viewModel: MeasurementHistoryViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    PageScaffold(
        title = stringResource(Res.string.history_title),
        onBack = onBack,
        breadcrumb = listOfNotNull(state.client?.name),
    ) {
        state.versions.forEachIndexed { index, version ->
            val previous = state.versions.getOrNull(index + 1)
            Column(Modifier.padding(vertical = 14.dp)) {
                val origin = when {
                    previous == null -> stringResource(Res.string.history_first)
                    version.orderId != null -> stringResource(Res.string.history_from_order)
                    else -> null
                }
                BasicText(
                    listOfNotNull(Format.longDate(version.takenOn).replaceFirstChar { it.uppercase() }, origin).joinToString(" · "),
                    style = type.body15Medium.copy(color = colors.textPrimary),
                )
                val changes = describeChanges(version, previous, state.catalog)
                BasicText(
                    changes.joinToString(" · ").ifEmpty { stringResource(Res.string.history_changes_none) },
                    modifier = Modifier.padding(top = 4.dp),
                    style = type.label13.copy(color = colors.textSecondary),
                )
            }
            Hairline()
        }
    }
}
