package com.tela.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tela.app.data.Format
import com.tela.app.data.Session
import com.tela.app.data.repository.OrderRepository
import com.tela.app.data.repository.TaskRepository
import com.tela.app.resources.Res
import com.tela.app.resources.agenda_empty_day
import com.tela.app.resources.agenda_none
import com.tela.app.resources.agenda_title
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BackHeader
import com.tela.app.ui.Hairline
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

data class AgendaState(val today: LocalDate, val focus: LocalDate, val days: List<AgendaDay>? = null)

/** Agenda : rendez-vous et tâches jour par jour, d'aujourd'hui à trois mois ; [focus] : le jour à montrer. */
class AgendaViewModel(focus: LocalDate?, orders: OrderRepository, tasks: TaskRepository) : ViewModel() {
    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    private val focusDay = focus ?: today

    val state: StateFlow<AgendaState> = combine(orders.observeOrders(), tasks.observeAllTasks()) { allOrders, allTasks ->
        val appointments = Agenda.appointments(allOrders, allTasks, today, today.plus(DatePeriod(months = 3)))
        AgendaState(today, focusDay, Agenda.days(appointments, keep = focusDay))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AgendaState(today, focusDay))
}

@Composable
fun AgendaScreen(viewModel: AgendaViewModel, onOpenOrder: (String) -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val list = rememberLazyListState()
    val days = state.days
    // Ouvert sur un jour (« Voir mercredi », frise) : on y descend directement.
    LaunchedEffect(days?.size) {
        val index = days?.indexOfFirst { it.date == state.focus } ?: -1
        if (index > 0) list.scrollToItem(index)
    }
    Column(Modifier.fillMaxSize().background(colors.surface).statusBarsPadding().padding(top = 12.dp)) {
        BackHeader(stringResource(Res.string.agenda_title), onBack, Modifier.padding(horizontal = 24.dp))
        if (days == null) return@Column
        // Zone sûre du bas : la dernière journée ne passe pas sous la barre de navigation du téléphone.
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(state = list, contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp + bottomInset)) {
            if (days.isEmpty()) item { BasicText(stringResource(Res.string.agenda_none), modifier = Modifier.padding(top = 24.dp), style = type.body15.copy(color = colors.textSecondary)) }
            items(days, key = { it.date.toString() }) { day ->
                Column {
                    BasicText(
                        Format.longDate(day.date).replace(",", "").replaceFirstChar { it.uppercase() },
                        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
                        style = type.body17Medium.copy(color = if (day.date == state.today) colors.textAccent else colors.textPrimary),
                    )
                    Hairline()
                    if (day.appointments.isEmpty()) {
                        BasicText(stringResource(Res.string.agenda_empty_day), modifier = Modifier.padding(vertical = 12.dp), style = type.body15.copy(color = colors.textSecondary))
                    }
                    day.appointments.forEach { a -> AppointmentLine(a, state.today, Session.finances) { onOpenOrder(a.orderId) } }
                }
            }
        }
    }
}
