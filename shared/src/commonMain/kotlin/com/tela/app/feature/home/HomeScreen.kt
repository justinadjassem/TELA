package com.tela.app.feature.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.data.Access
import com.tela.app.data.Format
import com.tela.app.data.Messages
import com.tela.app.data.Session
import com.tela.app.resources.Res
import com.tela.app.resources.home2_agenda
import com.tela.app.resources.home2_collected
import com.tela.app.resources.home2_delivered_on
import com.tela.app.resources.home2_delivered_tomorrow
import com.tela.app.resources.home2_empty_week
import com.tela.app.resources.home2_fitting_n
import com.tela.app.resources.home2_free_day
import com.tela.app.resources.home2_kind_delivery
import com.tela.app.resources.home2_kind_fitting
import com.tela.app.resources.home2_kind_task
import com.tela.app.resources.home2_late_order
import com.tela.app.resources.home2_late_order_detail
import com.tela.app.resources.home2_late_task
import com.tela.app.resources.home2_meetings_today
import com.tela.app.resources.home2_meetings_today_first
import com.tela.app.resources.home2_money
import com.tela.app.resources.home2_next
import com.tela.app.resources.home2_next_none
import com.tela.app.resources.home2_nothing_today
import com.tela.app.resources.home2_notifications
import com.tela.app.resources.home2_notifications_none
import com.tela.app.resources.home2_on_orders
import com.tela.app.resources.home2_on_total
import com.tela.app.resources.home2_rdv
import com.tela.app.resources.home2_remind
import com.tela.app.resources.home2_see_day
import com.tela.app.resources.home2_start
import com.tela.app.resources.home2_start_progress
import com.tela.app.resources.home2_start_time
import com.tela.app.resources.home2_step_client
import com.tela.app.resources.home2_step_client_hint
import com.tela.app.resources.home2_step_done
import com.tela.app.resources.home2_step_order
import com.tela.app.resources.home2_step_order_hint
import com.tela.app.resources.home2_step_templates
import com.tela.app.resources.home2_step_templates_hint
import com.tela.app.resources.home2_step_workshop
import com.tela.app.resources.home2_to_collect
import com.tela.app.resources.home2_to_collect_title
import com.tela.app.resources.home2_today
import com.tela.app.resources.home2_todo
import com.tela.app.resources.home2_unpaid
import com.tela.app.resources.home2_unpaid_detail
import com.tela.app.resources.home2_warn
import com.tela.app.resources.home2_week
import com.tela.app.resources.home2_welcome
import com.tela.app.resources.home_debt_delivered
import com.tela.app.resources.home_debt_delivery
import com.tela.app.resources.home_debt_no_date
import com.tela.app.resources.home_debts_title
import com.tela.app.resources.home_debts_total
import com.tela.app.resources.home_hello
import com.tela.app.resources.home_hello_anonymous
import com.tela.app.resources.home_week_days
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.Hairline
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.tabBarClearance
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Accueil (maquette A1 à A3) : la journée à l'heure, ce qui est à traiter, l'argent. Pour un
 * atelier tout neuf, la carte « Bien démarrer ».
 */
@Composable
fun HomeScreen(
    onNewOrder: () -> Unit,
    onNewClient: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenOrder: (String) -> Unit,
    onOpenMember: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenAgenda: (LocalDate?) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val s = state.summary
    val today = s?.today ?: kotlin.time.Clock.System.todayIn(kotlinx.datetime.TimeZone.currentSystemDefault())
    val finances = Session.finances
    Box(Modifier.fillMaxSize().background(colors.surface)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = tabBarClearance()),
        ) {
            // En-tête : date, bonjour, la journée en une phrase, la cloche des rappels.
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    BasicText(Format.longDate(today).replace(",", "").replaceFirstChar { it.uppercase() }, style = type.label13.copy(color = colors.textSecondary))
                    val first = (Session.access as? Access.Staff)?.name?.trim()?.substringBefore(' ') ?: s?.firstName.orEmpty()
                    BasicText(
                        if (first.isBlank()) stringResource(Res.string.home_hello_anonymous) else stringResource(Res.string.home_hello, first),
                        style = type.title30.copy(color = colors.textPrimary),
                    )
                    if (s != null) {
                        Spacer(Modifier.height(4.dp))
                        BasicText(subtitle(s, state.onboarding != null && state.orders.isEmpty()), style = type.body15.copy(color = colors.textSecondary))
                    }
                }
                Spacer(Modifier.width(12.dp))
                BellButton(unread = state.unreadAlerts, onClick = viewModel::openNotifications)
            }
            if (s == null) return@Column

            // Atelier tout neuf : les 4 étapes pour bien démarrer.
            state.onboarding?.let { steps ->
                SectionTitle(stringResource(Res.string.home2_start))
                OnboardingCard(steps, templateCount = state.templateCount, onNewClient = onNewClient, onNewOrder = onNewOrder, onOpenTemplates = onOpenTemplates)
            }

            SectionTitle(stringResource(Res.string.home2_week), trailing = weekRange(s.week.first().date, s.week.last().date))
            WeekStrip(s, onDay = onOpenAgenda)

            if (state.orders.isEmpty()) {
                Spacer(Modifier.height(12.dp))
                BasicText(stringResource(Res.string.home2_empty_week), style = type.body15.copy(color = colors.textSecondary))
                return@Column
            }

            // Aujourd'hui : rendez-vous à l'heure, ou la journée libre et le prochain rendez-vous.
            SectionTitle(stringResource(Res.string.home2_today), action = stringResource(Res.string.home2_agenda) to { onOpenAgenda(null) })
            if (s.todayAppointments.isEmpty()) {
                FreeDayCard(s.nextAppointment, onSeeDay = onOpenAgenda)
            } else {
                s.todayAppointments.forEach { a -> AppointmentLine(a, today, finances) { onOpenOrder(a.orderId) } }
            }

            // À traiter : retards, frais, salaires, avec l'action qui va avec.
            if (s.alerts.isNotEmpty()) {
                SectionTitle(stringResource(Res.string.home2_todo), count = s.alerts.size)
                s.alerts.forEach { alert -> ToDoRow(alert, today, state.workshopName, onOpenOrder, onOpenMember) }
            }

            if (finances) {
                SectionTitle(stringResource(Res.string.home2_money))
                MoneyCard(s, onClick = viewModel::openDebts)
            }
        }

        when (state.sheet) {
            HomeSheet.Notifications -> BottomSheet(stringResource(Res.string.home2_notifications), onDismiss = viewModel::closeSheet) {
                val alerts = s?.alerts.orEmpty()
                if (alerts.isEmpty()) BasicText(stringResource(Res.string.home2_notifications_none), style = type.body15.copy(color = colors.textSecondary))
                alerts.forEach { alert ->
                    ToDoRow(alert, today, state.workshopName, { viewModel.closeSheet(); onOpenOrder(it) }, { viewModel.closeSheet(); onOpenMember(it) })
                }
                Spacer(Modifier.height(12.dp))
            }
            HomeSheet.Debts -> if (s != null) BottomSheet(stringResource(Res.string.home_debts_title), onDismiss = viewModel::closeSheet) {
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
            else -> Unit
        }
    }
}

/** « 3 rendez-vous aujourd'hui, le premier à 10:00. » */
@Composable
private fun subtitle(s: HomeSummary, newWorkshop: Boolean): String {
    if (newWorkshop) return stringResource(Res.string.home2_welcome)
    val meetings = s.meetingsToday
    if (meetings.isEmpty()) return stringResource(Res.string.home2_nothing_today)
    val firstTime = meetings.firstOrNull { it.time != null }?.time
    return if (firstTime != null) pluralStringResource(Res.plurals.home2_meetings_today_first, meetings.size, meetings.size, Format.time(firstTime))
    else pluralStringResource(Res.plurals.home2_meetings_today, meetings.size, meetings.size)
}

/** « 21 – 27 déc. », ou « 29 déc. – 4 janv. » à cheval sur deux mois. */
internal fun weekRange(from: LocalDate, to: LocalDate): String =
    if (from.month == to.month) "${from.day} – ${Format.shortDate(to)}" else "${Format.shortDate(from)} – ${Format.shortDate(to)}"

@Composable
private fun BellButton(unread: Boolean, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val label = stringResource(Res.string.home2_notifications)
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(colors.neutral)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        TelaIcon(TelaIcons.Bell, colors.textPrimary)
        if (unread) Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 11.dp).size(8.dp).clip(CircleShape).background(Color(0xFFE5484D)))
    }
}

@Composable
private fun SectionTitle(text: String, count: Int? = null, trailing: String? = null, action: Pair<String, () -> Unit>? = null) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Row(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(text, style = type.body17Medium.copy(color = colors.textPrimary))
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            BasicText(
                count.toString(),
                modifier = Modifier.clip(CircleShape).background(colors.accentLight).padding(horizontal = 9.dp, vertical = 2.dp),
                style = type.label12Strong.copy(color = colors.textPrimary),
            )
        }
        Spacer(Modifier.weight(1f))
        if (trailing != null) BasicText(trailing, style = type.label13.copy(color = colors.textSecondary))
        if (action != null) {
            Row(Modifier.clip(CircleShape).clickable(onClick = action.second).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(action.first, style = type.body15Medium.copy(color = colors.textPrimary))
                TelaIcon(TelaIcons.ChevronRight, colors.textPrimary)
            }
        }
    }
}

/** Carte « Bien démarrer » : progression et les 4 étapes, chacune ouvre son écran. */
@Composable
private fun OnboardingCard(steps: Onboarding, templateCount: Int, onNewClient: () -> Unit, onNewOrder: () -> Unit, onOpenTemplates: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.soft).padding(16.dp)) {
        Row {
            BasicText(stringResource(Res.string.home2_start_progress, steps.doneCount), modifier = Modifier.weight(1f), style = type.label13.copy(color = colors.textSecondary))
            BasicText(stringResource(Res.string.home2_start_time), style = type.label13.copy(color = colors.textSecondary))
        }
        Spacer(Modifier.height(8.dp))
        ProgressBar(steps.doneCount / 4f, Color(0xFF2E8B57))
        Spacer(Modifier.height(8.dp))
        StepRow(1, stringResource(Res.string.home2_step_workshop), stringResource(Res.string.home2_step_done), done = true, onClick = null)
        StepRow(2, stringResource(Res.string.home2_step_client), stringResource(Res.string.home2_step_client_hint), steps.hasClient, onNewClient)
        StepRow(3, stringResource(Res.string.home2_step_order), stringResource(Res.string.home2_step_order_hint), steps.hasOrder, onNewOrder)
        StepRow(4, stringResource(Res.string.home2_step_templates), stringResource(Res.string.home2_step_templates_hint, templateCount), steps.templatesChecked, onOpenTemplates, last = true)
    }
}

@Composable
private fun StepRow(n: Int, title: String, hint: String, done: Boolean, onClick: (() -> Unit)?, last: Boolean = false) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val green = Color(0xFF2E8B57)
    Column(Modifier.fillMaxWidth().then(if (!done && onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(if (done) green else colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (done) TelaIcon(TelaIcons.Check, Color.White)
                else BasicText(n.toString(), style = type.label12Strong.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(title, style = type.body15Medium.copy(color = if (done) green else colors.textPrimary))
                BasicText(hint, style = type.label13.copy(color = colors.textSecondary))
            }
            if (!done && onClick != null) TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
        }
        if (!last) Hairline()
    }
}

@Composable
private fun ProgressBar(fraction: Float, color: Color) {
    val colors = TelaTheme.colors
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(colors.track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).clip(CircleShape).background(color))
    }
}

/** Frise des 7 prochains jours : aujourd'hui en orange, les jours chargés en gris avec « 2 rdv ». */
@Composable
private fun WeekStrip(s: HomeSummary, onDay: (LocalDate) -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val letters = stringResource(Res.string.home_week_days).split(',')
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        s.week.forEach { day ->
            val isToday = day.date == s.today
            val busy = day.appointments > 0
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onDay(day.date) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(letters.getOrElse(day.date.dayOfWeek.ordinal) { "" }, style = type.label12.copy(color = colors.textSecondary))
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(
                        when {
                            isToday -> colors.accent
                            busy -> colors.neutral
                            else -> colors.surface
                        }
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        day.date.day.toString(),
                        style = type.body15Medium.copy(color = if (isToday) colors.textOnAccent else colors.textPrimary, textAlign = TextAlign.Center),
                    )
                }
                Spacer(Modifier.height(4.dp))
                BasicText(
                    if (busy) stringResource(Res.string.home2_rdv, day.appointments) else " ",
                    style = type.label12.copy(color = colors.textSecondary),
                )
            }
        }
    }
}

/** « Journée libre » : le prochain rendez-vous et un bouton pour voir ce jour-là. */
@Composable
private fun FreeDayCard(next: Appointment?, onSeeDay: (LocalDate?) -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.soft).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TelaIcon(TelaIcons.Sun, colors.textPrimary)
            Spacer(Modifier.width(8.dp))
            BasicText(stringResource(Res.string.home2_free_day), style = type.body15Medium.copy(color = colors.textPrimary))
        }
        Spacer(Modifier.height(6.dp))
        if (next == null) {
            BasicText(stringResource(Res.string.home2_next_none), style = type.body15.copy(color = colors.textSecondary))
            return@Column
        }
        val weekday = Format.longDate(next.date).substringBefore(',')
        val whenText = "$weekday ${next.date.day}" + (next.time?.let { " à ${Format.time(it)}" } ?: "")
        BasicText(
            stringResource(Res.string.home2_next, whenText, kindLabel(next.kind).lowercase(), next.clientName),
            style = type.body15.copy(color = colors.textSecondary),
        )
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.clip(CircleShape).background(colors.surface).clickable(role = Role.Button) { onSeeDay(next.date) }.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            BasicText(stringResource(Res.string.home2_see_day, weekday), style = type.body15Medium.copy(color = colors.textPrimary))
        }
    }
}

@Composable
internal fun kindLabel(kind: AppointmentKind): String = stringResource(
    when (kind) {
        AppointmentKind.Fitting -> Res.string.home2_kind_fitting
        AppointmentKind.Delivery -> Res.string.home2_kind_delivery
        AppointmentKind.Task -> Res.string.home2_kind_task
    }
)

/** Pastille du type de rendez-vous : essayage (orange), livraison (bleu), tâche (gris). */
@Composable
internal fun KindBadge(kind: AppointmentKind) {
    val colors = TelaTheme.colors
    val dark = colors.surface.red < 0.5f
    val (background, content) = when (kind) {
        AppointmentKind.Fitting -> colors.accentLight to colors.textAccent
        AppointmentKind.Delivery -> (if (dark) Color(0xFF1E2A40) else Color(0xFFE3ECFB)) to (if (dark) Color(0xFF8DB4F5) else Color(0xFF2F5FB3))
        AppointmentKind.Task -> colors.neutral to colors.textSecondary
    }
    val icon = when (kind) {
        AppointmentKind.Fitting -> TelaIcons.Scissors
        AppointmentKind.Delivery -> TelaIcons.Bag
        AppointmentKind.Task -> TelaIcons.TaskSquare
    }
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(background).padding(horizontal = 7.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TelaIcon(icon, content)
        BasicText(kindLabel(kind), style = TelaTheme.typography.label12Strong.copy(color = content))
    }
}

/** Ligne d'agenda : heure à gauche, type, client, et ce qu'il y a à faire. */
@Composable
internal fun AppointmentLine(a: Appointment, today: LocalDate, finances: Boolean, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.widthIn(min = 64.dp).width(64.dp)) {
                when {
                    a.time == null -> BasicText("Journée", style = type.label13.copy(color = colors.textSecondary))
                    a.isTask -> {
                        BasicText("Avant", style = type.label12.copy(color = colors.textSecondary))
                        BasicText(Format.time(a.time), style = type.body15Medium.copy(color = colors.textPrimary))
                    }
                    else -> BasicText(Format.time(a.time), style = type.body15Medium.copy(color = colors.textPrimary))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                KindBadge(a.kind)
                BasicText(a.clientName, style = type.body17Medium.copy(color = colors.textPrimary))
                BasicText(detail(a, today, finances), style = type.label13.copy(color = colors.textSecondary))
            }
            TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
        }
        Hairline()
    }
}

@Composable
private fun detail(a: Appointment, today: LocalDate, finances: Boolean): String = buildList {
    add(a.title)
    when (a.kind) {
        AppointmentKind.Fitting -> a.fittingNumber?.let { add(stringResource(Res.string.home2_fitting_n, it)) }
        AppointmentKind.Delivery -> if (finances && a.toCollect > 0) add(stringResource(Res.string.home2_to_collect, Format.amount(a.toCollect)))
        AppointmentKind.Task -> {
            a.orderTitle?.let(::add)
            a.orderDelivery?.let { d ->
                add(if (d == today.plus(DatePeriod(days = 1))) stringResource(Res.string.home2_delivered_tomorrow) else stringResource(Res.string.home2_delivered_on, Format.shortDate(d)))
            }
        }
    }
}.joinToString(" · ")

/** Point « À traiter » : icône, quoi, détail, et l'action (Relancer, Prévenir) ou l'ouverture. */
@Composable
internal fun ToDoRow(alert: HomeAlert, today: LocalDate, workshop: String, onOpenOrder: (String) -> Unit, onOpenMember: (String) -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val uri = LocalUriHandler.current
    data class Row4(val title: String, val detail: String, val danger: Boolean, val action: Pair<String, () -> Unit>?, val open: () -> Unit)
    val row = when (alert) {
        is HomeAlert.LateOrder -> Row4(
            stringResource(Res.string.home2_late_order),
            stringResource(Res.string.home2_late_order_detail, alert.order.clientName, alert.order.title.lowercase(), Format.shortDate(alert.order.deliveryDate!!)),
            danger = true,
            action = alert.clientPhone.takeIf { it.isNotBlank() }?.let { phone ->
                stringResource(Res.string.home2_warn) to {
                    runCatching { uri.openUri(Messages.whatsappUrl(phone, Messages.lateOrder(alert.order.clientName, alert.order.title, workshop))) }
                    Unit
                }
            },
            open = { onOpenOrder(alert.order.id) },
        )
        is HomeAlert.UnpaidDelivered -> Row4(
            stringResource(Res.string.home2_unpaid),
            stringResource(Res.string.home2_unpaid_detail, alert.order.clientName, alert.order.title, Format.amount(alert.order.remainingToPay)),
            danger = false, action = null, open = { onOpenOrder(alert.order.id) },
        )
        is HomeAlert.LateTask -> Row4(
            stringResource(Res.string.home2_late_task),
            listOfNotNull(alert.task.title, alert.task.orderTitle, alert.assignee).joinToString(" · "),
            danger = true, action = null, open = { onOpenOrder(alert.task.orderId) },
        )
        is HomeAlert.Team -> {
            val r = alert.reminder
            Row4(
                r.title, r.text, danger = false,
                action = if (r.feeLabel != null && r.dueDate != null && alert.phone.isNotBlank()) {
                    stringResource(Res.string.home2_remind) to {
                        val name = r.title.substringAfter(" de ").removeSuffix(" en retard")
                        runCatching { uri.openUri(Messages.whatsappUrl(alert.phone, Messages.feeReminder(name, r.feeLabel, r.amount, r.dueDate, today, workshop))) }
                        Unit
                    }
                } else null,
                open = { onOpenMember(r.memberId) },
            )
        }
    }
    Column(Modifier.fillMaxWidth().clickable(onClick = row.open)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(if (row.danger) Color(0x1FE5484D) else colors.accentLight),
                contentAlignment = Alignment.Center,
            ) {
                TelaIcon(if (alert is HomeAlert.Team || alert is HomeAlert.UnpaidDelivered) TelaIcons.Wallet else TelaIcons.Clock, if (row.danger) Color(0xFFE5484D) else colors.textAccent)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(row.title, style = type.body15Medium.copy(color = colors.textPrimary))
                BasicText(row.detail, style = type.label13.copy(color = colors.textSecondary))
            }
            Spacer(Modifier.width(8.dp))
            val action = row.action
            if (action != null) {
                Box(Modifier.clip(CircleShape).background(colors.neutral).clickable(role = Role.Button, onClick = action.second).padding(horizontal = 14.dp, vertical = 8.dp)) {
                    BasicText(action.first, style = type.body15Medium.copy(color = colors.textPrimary))
                }
            } else {
                TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
            }
        }
        Hairline()
    }
}

/** « Argent » : reste à encaisser en grand, et la part déjà encaissée. */
@Composable
private fun MoneyCard(s: HomeSummary, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.soft)
            .clickable(role = Role.Button, enabled = s.debts.isNotEmpty(), onClick = onClick).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TelaIcon(TelaIcons.Wallet, colors.textSecondary)
            Spacer(Modifier.width(8.dp))
            BasicText(stringResource(Res.string.home2_to_collect_title), modifier = Modifier.weight(1f), style = type.label13.copy(color = colors.textSecondary))
            if (s.debts.isNotEmpty()) TelaIcon(TelaIcons.ChevronRight, colors.textTertiary)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            BasicText(Format.amount(s.toCollect), style = type.title30.copy(color = colors.textPrimary))
            if (s.debts.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                BasicText(pluralStringResource(Res.plurals.home2_on_orders, s.debts.size, s.debts.size), modifier = Modifier.padding(bottom = 5.dp), style = type.label13.copy(color = colors.textSecondary))
            }
        }
        if (s.totalDue > 0) {
            Spacer(Modifier.height(12.dp))
            ProgressBar(s.collected.toFloat() / s.totalDue, colors.inverse)
            Spacer(Modifier.height(6.dp))
            Row {
                BasicText(stringResource(Res.string.home2_collected, Format.amount(s.collected)), modifier = Modifier.weight(1f), style = type.label12Strong.copy(color = colors.textPrimary))
                BasicText(stringResource(Res.string.home2_on_total, Format.amount(s.totalDue)), style = type.label12.copy(color = colors.textSecondary))
            }
        }
    }
}

/** « Kossi Agbeko — Kaftan en lainage · livrée · 20 000 F » */
@Composable
private fun DebtRow(debt: Debt, today: LocalDate, onClick: () -> Unit) {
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
