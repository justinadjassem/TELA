package com.tela.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.data.Format
import com.tela.app.data.Order
import com.tela.app.data.OrderStatus
import com.tela.app.feature.orders.StatusLabel
import com.tela.app.resources.Res
import com.tela.app.resources.home_alert_late
import com.tela.app.resources.home_alert_task
import com.tela.app.resources.home_alert_task_who
import com.tela.app.resources.home_alert_unpaid
import com.tela.app.resources.home_alerts
import com.tela.app.resources.home_alerts_less
import com.tela.app.resources.home_alerts_more
import com.tela.app.resources.home_alerts_none
import com.tela.app.resources.home_day_none
import com.tela.app.resources.home_debts_count
import com.tela.app.resources.home_debt_no_date
import com.tela.app.resources.home_debt_delivery
import com.tela.app.resources.home_debt_delivered
import com.tela.app.resources.home_debts_total
import com.tela.app.resources.home_debts_title
import com.tela.app.resources.home_deliveries
import com.tela.app.resources.home_delivery
import com.tela.app.resources.home_fitting
import com.tela.app.resources.home_fittings
import com.tela.app.resources.home_hello
import com.tela.app.resources.home_hello_anonymous
import com.tela.app.resources.home_task
import com.tela.app.resources.home_tasks
import com.tela.app.resources.home_tasks_today
import com.tela.app.resources.home_tasks_today_none
import com.tela.app.resources.home_to_collect
import com.tela.app.resources.home_today
import com.tela.app.resources.home_today_delivery
import com.tela.app.resources.home_today_fitting
import com.tela.app.resources.home_today_none
import com.tela.app.resources.home_week
import com.tela.app.resources.home_week_days
import com.tela.app.resources.order_header
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.Dot
import com.tela.app.ui.FilledIconButton
import com.tela.app.data.Access
import com.tela.app.data.Session
import com.tela.app.ui.Hairline
import com.tela.app.ui.LinkButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.tabBarClearance
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Accueil (étape 4b, hors maquette) : ce que le tailleur a à faire aujourd'hui et ce qui demande
 * son attention, sans fouiller les onglets.
 */
@Composable
fun HomeScreen(
    onNewOrder: () -> Unit,
    onOpenOrder: (String) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenMember: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val s = state.summary
    if (s == null) {
        // Premier chargement (Firestore peut mettre quelques secondes) : la date et le bonjour
        // tout de suite, plutôt qu'un écran vide.
        val today = kotlin.time.Clock.System.todayIn(kotlinx.datetime.TimeZone.currentSystemDefault())
        Column(Modifier.fillMaxSize().background(colors.surface).statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 20.dp)) {
            BasicText(Format.longDate(today).replace(",", "").replaceFirstChar { it.uppercase() }, style = type.label13.copy(color = colors.textSecondary))
            BasicText(stringResource(Res.string.home_hello_anonymous), style = type.title30.copy(color = colors.textPrimary))
        }
        return
    }
    Box(Modifier.fillMaxSize().background(colors.surface)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = tabBarClearance()),
        ) {
            // En-tête
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(
                        Format.longDate(s.today).replace(",", "").replaceFirstChar { it.uppercase() },
                        style = type.label13.copy(color = colors.textSecondary),
                    )
                    // Une personne de l'équipe est saluée par son prénom, pas par celui du patron.
                    val firstName = (Session.access as? Access.Staff)?.name?.trim()?.substringBefore(' ') ?: s.firstName
                    BasicText(
                        if (firstName.isBlank()) stringResource(Res.string.home_hello_anonymous) else stringResource(Res.string.home_hello, firstName),
                        style = type.title30.copy(color = colors.textPrimary),
                    )
                }
                if (Session.permissions.orders) FilledIconButton(TelaIcons.Plus, stringResource(Res.string.order_header), onNewOrder)
            }

            // Trois chiffres du jour
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(s.deliveriesToday, stringResource(if (s.deliveriesToday == 1) Res.string.home_delivery else Res.string.home_deliveries), onOpenOrders, Modifier.weight(1f))
                StatCard(s.fittingsToday, stringResource(if (s.fittingsToday == 1) Res.string.home_fitting else Res.string.home_fittings), onOpenOrders, Modifier.weight(1f))
                StatCard(s.tasksDueToday.size, stringResource(if (s.tasksDueToday.size == 1) Res.string.home_task else Res.string.home_tasks), viewModel::openTasksToday, Modifier.weight(1f))
            }

            // Cette semaine
            SectionTitle(stringResource(Res.string.home_week))
            WeekStrip(s, viewModel::openDay)

            // À surveiller
            SectionTitle(stringResource(Res.string.home_alerts), count = s.alerts.size.takeIf { it > 0 })
            if (s.alerts.isEmpty()) {
                BasicText(stringResource(Res.string.home_alerts_none), style = type.body15.copy(color = colors.textSecondary))
            }
            val shown = if (state.showAllAlerts) s.alerts else s.alerts.take(4)
            shown.forEach { alert -> AlertRow(alert, onOpenOrder, onOpenMember) }
            if (s.alerts.size > 4) {
                LinkButton(
                    if (state.showAllAlerts) stringResource(Res.string.home_alerts_less) else stringResource(Res.string.home_alerts_more, s.alerts.size),
                    viewModel::toggleAlerts,
                )
            }

            // Aujourd'hui
            SectionTitle(stringResource(Res.string.home_today))
            if (s.todayItems.isEmpty()) {
                BasicText(stringResource(Res.string.home_today_none), style = type.body15.copy(color = colors.textSecondary))
            }
            s.todayItems.forEach { item -> AppointmentRow(item.order, item.isDelivery) { onOpenOrder(item.order.id) } }

            // Reste à encaisser (caché sans le droit « finances »)
            if (Session.finances) {
            Spacer(Modifier.height(24.dp))
            // Un appui détaille qui doit quoi.
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.soft)
                    .clickable(role = Role.Button, enabled = s.debts.isNotEmpty(), onClick = viewModel::openDebts)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    BasicText(stringResource(Res.string.home_to_collect), style = type.body15Medium.copy(color = colors.textPrimary))
                    if (s.debts.isNotEmpty()) {
                        BasicText(
                            pluralStringResource(Res.plurals.home_debts_count, s.debts.size, s.debts.size),
                            style = type.label13.copy(color = colors.textSecondary),
                        )
                    }
                }
                BasicText(Format.amount(s.toCollect), style = type.input24.copy(color = colors.textPrimary))
                if (s.debts.isNotEmpty()) {
                    Spacer(Modifier.size(6.dp))
                    TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
                }
            }
            }
        }

        when (val sheet = state.sheet) {
            is HomeSheet.Day -> {
                val dayOrders = state.orders.filter { it.status != OrderStatus.Delivered && (it.deliveryDate == sheet.date || it.fittingDate == sheet.date) }
                BottomSheet(Format.longDate(sheet.date).replaceFirstChar { it.uppercase() }, onDismiss = viewModel::closeSheet) {
                    if (dayOrders.isEmpty()) BasicText(stringResource(Res.string.home_day_none), style = type.body15.copy(color = colors.textSecondary))
                    dayOrders.forEach { o ->
                        AppointmentRow(o, isDelivery = o.deliveryDate == sheet.date) {
                            viewModel.closeSheet()
                            onOpenOrder(o.id)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
            HomeSheet.TasksToday -> BottomSheet(stringResource(Res.string.home_tasks_today), onDismiss = viewModel::closeSheet) {
                if (s.tasksDueToday.isEmpty()) BasicText(stringResource(Res.string.home_tasks_today_none), style = type.body15.copy(color = colors.textSecondary))
                s.tasksDueToday.forEach { t ->
                    Column(Modifier.fillMaxWidth().clickable {
                        viewModel.closeSheet()
                        onOpenOrder(t.orderId)
                    }) {
                        Column(Modifier.padding(vertical = 12.dp)) {
                            BasicText(t.title, style = type.body15Medium.copy(color = colors.textPrimary))
                            BasicText("${t.orderTitle} · ${t.clientName}", style = type.label13.copy(color = colors.textSecondary))
                        }
                        Hairline()
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            HomeSheet.Debts -> BottomSheet(stringResource(Res.string.home_debts_title), onDismiss = viewModel::closeSheet) {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(stringResource(Res.string.home_debts_total), modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textSecondary))
                    BasicText(Format.amount(s.toCollect), style = type.input24.copy(color = colors.textPrimary))
                }
                Hairline()
                s.debts.forEach { debt ->
                    DebtRow(debt, s.today) {
                        viewModel.closeSheet()
                        debt.orderId?.let(onOpenOrder)
                        debt.groupId?.let(onOpenGroup)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            null -> Unit
        }
    }
}

@Composable
private fun SectionTitle(text: String, count: Int? = null) {
    val colors = TelaTheme.colors
    Row(Modifier.padding(top = 28.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(text, modifier = Modifier.weight(1f), style = TelaTheme.typography.body17Medium.copy(color = colors.textPrimary))
        if (count != null) {
            BasicText(
                count.toString(),
                modifier = Modifier.clip(CircleShape).background(colors.accentLight).padding(horizontal = 10.dp, vertical = 2.dp),
                style = TelaTheme.typography.label12Strong.copy(color = colors.textPrimary),
            )
        }
    }
}

@Composable
private fun StatCard(value: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TelaTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.soft)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$value $label" }
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        BasicText(value.toString(), style = TelaTheme.typography.value28.copy(color = colors.textPrimary))
        BasicText(label, maxLines = 1, style = TelaTheme.typography.label13.copy(color = colors.textSecondary))
    }
}

/** Frise de la semaine (lundi → dimanche) : un point plein par livraison, un rond par essayage. */
@Composable
private fun WeekStrip(s: HomeSummary, onDay: (kotlinx.datetime.LocalDate) -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val letters = stringResource(Res.string.home_week_days).split(',')
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        s.week.forEach { day ->
            val isToday = day.date == s.today
            Column(
                Modifier
                    .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onDay(day.date) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(letters.getOrElse(day.date.dayOfWeek.ordinal) { "" }, style = type.label12.copy(color = colors.textSecondary))
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(if (isToday) colors.inverse else colors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        day.date.day.toString(),
                        style = type.body15Medium.copy(
                            color = if (isToday) colors.textInverse else colors.textPrimary,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(day.deliveries.coerceAtMost(3)) { Dot(colors.statusNeutral, Modifier.size(6.dp)) }
                    repeat(day.fittings.coerceAtMost(3)) { Box(Modifier.size(6.dp).border(1.2.dp, colors.statusNeutral, CircleShape)) }
                }
            }
        }
    }
}

@Composable
private fun AlertRow(alert: HomeAlert, onOpenOrder: (String) -> Unit, onOpenMember: (String) -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val (text, onClick) = when (alert) {
        is HomeAlert.LateOrder -> stringResource(Res.string.home_alert_late, alert.order.title, alert.order.clientName, alert.daysLate) to { onOpenOrder(alert.order.id) }
        is HomeAlert.UnpaidDelivered -> stringResource(Res.string.home_alert_unpaid, alert.order.title, alert.order.clientName, Format.amount(alert.order.remainingToPay)) to { onOpenOrder(alert.order.id) }
        is HomeAlert.LateTask -> (
            if (alert.assignee != null) stringResource(Res.string.home_alert_task_who, alert.task.title, alert.task.orderTitle, alert.assignee)
            else stringResource(Res.string.home_alert_task, alert.task.title, alert.task.orderTitle)
            ) to { onOpenOrder(alert.task.orderId) }
        is HomeAlert.Team -> "${alert.reminder.title} — ${alert.reminder.text}" to { onOpenMember(alert.reminder.memberId) }
    }
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.padding(top = 6.dp)) { Dot(colors.accent) }
            BasicText(text, style = type.body15.copy(color = colors.textPrimary))
        }
        Hairline()
    }
}

@Composable
private fun AppointmentRow(order: Order, isDelivery: Boolean, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(order.clientName, style = type.body15Medium.copy(color = colors.textPrimary))
                BasicText(
                    "${stringResource(if (isDelivery) Res.string.home_today_delivery else Res.string.home_today_fitting)} · ${order.title}",
                    style = type.label13.copy(color = colors.textSecondary),
                )
            }
            StatusLabel(order.status)
        }
        Hairline()
    }
}

/** « Kossi Agbeko — Kaftan en lainage · livrée · 20 000 F » */
@Composable
private fun DebtRow(debt: Debt, today: kotlinx.datetime.LocalDate, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(debt.debtor, style = type.body15Medium.copy(color = colors.textPrimary))
                val state = when {
                    debt.delivered -> stringResource(Res.string.home_debt_delivered)
                    debt.deliveryDate != null -> stringResource(Res.string.home_debt_delivery, Format.dayDateWithYear(debt.deliveryDate, today))
                    else -> stringResource(Res.string.home_debt_no_date)
                }
                BasicText("${debt.subject} · $state", style = type.label13.copy(color = if (debt.delivered) colors.textAccent else colors.textSecondary))
            }
            Spacer(Modifier.size(12.dp))
            BasicText(Format.amount(debt.remaining), style = type.body15Medium.copy(color = colors.textPrimary))
            Spacer(Modifier.size(6.dp))
            TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
        }
        Hairline()
    }
}
