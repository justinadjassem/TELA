package com.tela.app.feature.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.data.Format
import com.tela.app.data.Order
import com.tela.app.data.OrderStatus
import com.tela.app.data.TaskStatus
import com.tela.app.feature.clients.label
import com.tela.app.feature.measures.MeasurementGrid
import com.tela.app.feature.measures.MeasurementsForm
import com.tela.app.photos.LocalPhoto
import com.tela.app.resources.Res
import com.tela.app.resources.order_fitting_remove
import com.tela.app.resources.order_detail_add_fitting
import com.tela.app.resources.order_detail_fitting_n
import com.tela.app.ui.TimeChoice
import com.tela.app.resources.collect_action
import com.tela.app.resources.collect_paid_all
import com.tela.app.resources.tasks_title
import com.tela.app.resources.tasks_add
import com.tela.app.resources.tasks_none
import com.tela.app.resources.tasks_none_staff
import com.tela.app.resources.tasks_show_archived
import com.tela.app.resources.tasks_hide_archived
import com.tela.app.resources.tasks_nobody
import com.tela.app.resources.tasks_due
import com.tela.app.resources.tasks_late
import com.tela.app.resources.task_new_title
import com.tela.app.resources.task_edit_title
import com.tela.app.resources.task_what
import com.tela.app.resources.task_what_placeholder
import com.tela.app.resources.task_who
import com.tela.app.resources.task_no_team
import com.tela.app.resources.task_due
import com.tela.app.resources.task_no_due
import com.tela.app.resources.task_note
import com.tela.app.resources.task_note_placeholder
import com.tela.app.resources.task_status
import com.tela.app.resources.task_cancel_reason
import com.tela.app.resources.task_cancel_reason_placeholder
import com.tela.app.resources.task_whatsapp
import com.tela.app.resources.task_include_measures
import com.tela.app.resources.task_archive
import com.tela.app.resources.task_unarchive
import com.tela.app.resources.task_delete
import com.tela.app.resources.task_status_todo
import com.tela.app.resources.task_status_in_progress
import com.tela.app.resources.task_status_done
import com.tela.app.resources.task_status_cancelled
import com.tela.app.resources.task_message_due
import com.tela.app.resources.task_message_note
import com.tela.app.resources.task_message_measures
import com.tela.app.resources.action_save
import com.tela.app.resources.measures_step
import com.tela.app.resources.order_detail_advance
import com.tela.app.resources.order_detail_adjusted
import com.tela.app.resources.order_detail_count
import com.tela.app.resources.order_detail_delivered
import com.tela.app.resources.order_detail_delivery
import com.tela.app.resources.order_detail_fabric
import com.tela.app.resources.order_detail_fitting
import com.tela.app.resources.order_detail_header
import com.tela.app.resources.order_detail_measures
import com.tela.app.resources.order_detail_next
import com.tela.app.resources.order_detail_no_measures
import com.tela.app.resources.order_detail_price
import com.tela.app.resources.order_detail_remaining
import com.tela.app.resources.order_detail_today
import com.tela.app.resources.order_detail_units
import com.tela.app.resources.group_size
import com.tela.app.resources.order_header
import com.tela.app.resources.order_measures_validated
import com.tela.app.resources.orders_bucket_later
import com.tela.app.resources.orders_bucket_none
import com.tela.app.resources.orders_bucket_today
import com.tela.app.resources.orders_bucket_week
import com.tela.app.resources.orders_empty
import com.tela.app.resources.orders_late
import com.tela.app.resources.tab_orders
import com.tela.app.theme.TelaTheme
import com.tela.app.feature.measures.unitWord
import com.tela.app.feature.measures.invalidMeasuresMessage
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.BottomSheet
import com.tela.app.ui.CollapsibleHeader
import com.tela.app.ui.DateWheel
import com.tela.app.ui.LabeledField
import com.tela.app.ui.LineTextField
import com.tela.app.ui.LinkButton
import com.tela.app.ui.TelaIcon
import com.tela.app.ui.Dot
import com.tela.app.ui.FilledIconButton
import com.tela.app.data.Access
import com.tela.app.data.Session
import com.tela.app.ui.Hairline
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.tabBarClearance
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Instant

/** Pastille de statut : une seule couleur pour tous les statuts, en attendant un code couleur. */
@Composable
internal fun StatusLabel(status: OrderStatus) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Dot(TelaTheme.colors.statusNeutral)
        BasicText(stringResource(status.label()), style = TelaTheme.typography.body15.copy(color = TelaTheme.colors.textPrimary))
    }
}

// ---------------------------------------------------------------- 04 Commandes

@Composable
fun OrdersScreen(
    onNewOrder: () -> Unit,
    onOpen: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    viewModel: OrdersViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxSize().background(colors.surface).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(
                    Format.longDate(state.today).replace(",", "").replaceFirstChar { it.uppercase() },
                    style = type.label13.copy(color = colors.textSecondary),
                )
                BasicText(stringResource(Res.string.tab_orders), style = type.title30.copy(color = colors.textPrimary))
            }
            if (Session.permissions.orders) FilledIconButton(TelaIcons.Plus, stringResource(Res.string.order_header), onNewOrder)
        }
        val groups = state.groups ?: return
        if (groups.isEmpty()) {
            BasicText(
                stringResource(Res.string.orders_empty),
                modifier = Modifier.padding(24.dp),
                style = type.body15.copy(color = colors.textSecondary),
            )
            return
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = tabBarClearance())) {
            groups.forEach { (bucket, orders) ->
                item(key = "titre-${bucket.name}") {
                    BasicText(
                        stringResource(
                            when (bucket) {
                                OrderBucket.Today -> Res.string.orders_bucket_today
                                OrderBucket.ThisWeek -> Res.string.orders_bucket_week
                                OrderBucket.Later -> Res.string.orders_bucket_later
                                OrderBucket.NoDate -> Res.string.orders_bucket_none
                            }
                        ),
                        modifier = Modifier.padding(top = 18.dp, bottom = 4.dp),
                        style = type.label13.copy(color = colors.textSecondary),
                    )
                }
                items(orders, key = { it.key }) { item ->
                    when (item) {
                        is OrderItem.Single -> OrderRow(item.order, bucket, state.today, onClick = { onOpen(item.order.id) })
                        is OrderItem.Group -> GroupRow(item, bucket, state.today, onClick = { onOpenGroup(item.group.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderRow(order: Order, bucket: OrderBucket, today: kotlinx.datetime.LocalDate, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(order.clientName, style = type.body17Medium.copy(color = colors.textPrimary))
                val date = order.deliveryDate
                val late = date != null && date < today
                // Pour aujourd'hui, la date est sous-entendue ; une commande en retard la garde.
                val detail = buildList {
                    add(order.title)
                    if (date != null && (bucket != OrderBucket.Today || late)) add(Format.shortDayDate(date))
                    if (late) add(stringResource(Res.string.orders_late))
                }.joinToString(" · ")
                BasicText(detail, style = type.body15.copy(color = colors.textSecondary))
            }
            StatusLabel(order.status)
        }
        Hairline()
    }
}

/** « Mariage Valérie & Thomas · Groupe de 5 · jeu. 22 oct. » */
@Composable
private fun GroupRow(item: OrderItem.Group, bucket: OrderBucket, today: kotlinx.datetime.LocalDate, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(item.group.name, style = type.body17Medium.copy(color = colors.textPrimary))
                val date = item.deliveryDate
                val late = date != null && date < today
                val detail = buildList {
                    add(stringResource(Res.string.group_size, item.members.size))
                    if (date != null && (bucket != OrderBucket.Today || late)) add(Format.shortDayDate(date))
                    if (late) add(stringResource(Res.string.orders_late))
                }.joinToString(" · ")
                BasicText(detail, style = type.body15.copy(color = colors.textSecondary))
            }
            StatusLabel(item.status)
        }
        Hairline()
    }
}

// ---------------------------------------------------------------- 05 Détail commande

@Composable
fun OrderDetailScreen(
    viewModel: OrderDetailViewModel,
    onOpenClient: (String) -> Unit,
    onEditMeasurements: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val order = state.order ?: return
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val next = order.status.next
    Box(Modifier.fillMaxSize()) {
        PageScaffold(
            title = order.title,
            onBack = onBack,
            headerTitle = stringResource(Res.string.order_detail_header),
            // Avancer le statut : droit sur les commandes.
            bottomAction = if (next != null && Session.permissions.orders) {
                { PrimaryButton(stringResource(Res.string.order_detail_next, stringResource(next.label())), viewModel::advance) }
            } else {
                { BasicText(stringResource(Res.string.order_detail_delivered), style = type.body15Medium.copy(color = colors.textSecondary)) }
            },
            titleContent = {
                BasicText(
                    order.clientName,
                    modifier = Modifier.clickable(role = Role.Button) { onOpenClient(order.clientId) },
                    style = type.label13.copy(color = colors.textSecondary, textDecoration = TextDecoration.Underline),
                )
                Spacer(Modifier.height(6.dp))
                BasicText(order.title, style = type.title30.copy(color = colors.textPrimary))
            },
        ) {
            // Le statut ne change qu'avec le droit sur les commandes.
            StatusBar(order.status, viewModel::setStatus, enabled = Session.permissions.orders)
            Spacer(Modifier.height(16.dp))
            // Rendez-vous : essayages numérotés et livraison, avec l'heure si on la connaît. Les
            // modifier demande le droit sur les commandes.
            val canSchedule = Session.permissions.orders
            fun when_(date: kotlinx.datetime.LocalDate, time: kotlinx.datetime.LocalTime?): String {
                val day = Format.dayDateTime(date, time)
                return if (date == state.today) "Aujourd’hui · ${time?.let(Format::time) ?: day}" else day
            }
            order.fittings.forEachIndexed { index, fitting ->
                Box(Modifier.clickable(enabled = canSchedule) { viewModel.editFitting(index) }) {
                    DetailRow(
                        if (order.fittings.size > 1) stringResource(Res.string.order_detail_fitting_n, index + 1) else stringResource(Res.string.order_detail_fitting),
                        when_(fitting.date, fitting.time),
                    )
                }
            }
            order.deliveryDate?.let {
                Box(Modifier.clickable(enabled = canSchedule, onClick = viewModel::editDelivery)) {
                    DetailRow(stringResource(Res.string.order_detail_delivery), when_(it, order.deliveryTime))
                }
            }
            if (canSchedule && order.status != OrderStatus.Delivered) {
                LinkButton("+ " + stringResource(Res.string.order_detail_add_fitting), { viewModel.editFitting(null) })
            }
            order.fabric?.let { fabric ->
                DetailRow(stringResource(Res.string.order_detail_fabric), fabric.name) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(colors.track)) {
                        LocalPhoto(fabric.photo, Modifier.fillMaxSize(), maxSize = 96)
                    }
                }
            }
            if (order.price > 0) {
                DetailRow(stringResource(Res.string.order_detail_price), Format.amount(order.price))
                DetailRow(stringResource(Res.string.order_detail_advance), Format.amount(order.advance))
                PaymentLines(order.payments, state.today)
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(stringResource(Res.string.order_detail_remaining), modifier = Modifier.weight(1f), style = type.body15Medium.copy(color = colors.textPrimary))
                    BasicText(
                        if (order.remainingToPay > 0) Format.amount(order.remainingToPay) else stringResource(Res.string.collect_paid_all),
                        style = type.input24.copy(color = colors.textPrimary),
                    )
                }
                if (order.remainingToPay > 0) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Row(
                            Modifier.height(44.dp).clip(CircleShape).background(colors.neutral)
                                .clickable(role = Role.Button, onClick = viewModel::openCollect).padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(stringResource(Res.string.collect_action), style = type.body15Medium.copy(color = colors.textPrimary))
                        }
                    }
                }
            }

            // Mesures de la commande, repliables.
            Spacer(Modifier.height(16.dp))
            val fields = state.measurementFields
            CollapsibleHeader(stringResource(Res.string.order_detail_measures), state.measurementsCollapsed, viewModel::toggleMeasurements) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val adjusted = order.adjustedMeasurementIds.size
                    if (adjusted > 0) {
                        BasicText(
                            pluralStringResource(Res.plurals.order_detail_adjusted, adjusted, adjusted),
                            modifier = Modifier.clip(CircleShape).background(colors.accentLight).padding(horizontal = 10.dp, vertical = 3.dp),
                            style = type.label12Strong.copy(color = colors.textPrimary),
                        )
                    }
                    BasicText(stringResource(Res.string.order_detail_count, order.measurements.size), style = type.body15.copy(color = colors.textPrimary))
                }
            }
            if (!state.measurementsCollapsed) {
                if (order.measurements.isEmpty()) {
                    BasicText(
                        stringResource(Res.string.order_detail_no_measures),
                        modifier = Modifier.padding(top = 12.dp),
                        style = type.body15.copy(color = colors.textSecondary),
                    )
                }
                MeasurementGrid(fields.filter { it.id in order.measurements || state.template?.measurementIds?.contains(it.id) == true }, order.measurements, onEdit = if (Session.permissions.measure) onEditMeasurements else null)
                Spacer(Modifier.height(10.dp))
                val taken = Instant.fromEpochMilliseconds(order.createdAt).toLocalDateTime(TimeZone.currentSystemDefault()).date
                BasicText(stringResource(Res.string.order_detail_units, unitWord(), Format.shortDate(taken)), style = type.label13.copy(color = colors.textSecondary))
            }

            // Tâches confiées à l'équipe (étape 8b).
            Spacer(Modifier.height(24.dp))
            TasksSection(state, viewModel)
        }
        state.taskSheet?.let { TaskSheet(state, it, viewModel) }
        state.schedule?.let { draft -> ScheduleSheet(draft, state.today, viewModel) }
        state.collect?.let { draft ->
            CollectSheet(
                draft = draft,
                onChange = viewModel::updateCollect,
                onSave = viewModel::saveCollect,
                onDeliverWithout = viewModel::deliverWithoutCollecting,
                onDismiss = viewModel::closeCollect,
            )
        }
    }
}

/** Livraison ou essayage : date et heure facultative ; un essayage existant peut être retiré. */
@Composable
private fun ScheduleSheet(draft: ScheduleDraft, today: kotlinx.datetime.LocalDate, viewModel: OrderDetailViewModel) {
    val title = when {
        draft.kind == ScheduleKind.Delivery -> stringResource(Res.string.order_detail_delivery)
        draft.index == null -> stringResource(Res.string.order_detail_add_fitting)
        else -> stringResource(Res.string.order_detail_fitting_n, draft.index + 1)
    }
    BottomSheet(title, onDismiss = viewModel::closeSchedule) {
        DateWheel(selected = draft.date, onSelect = { viewModel.updateSchedule(draft.copy(date = it)) }, from = minOf(today, draft.date))
        Spacer(Modifier.height(16.dp))
        TimeChoice(draft.time, { viewModel.updateSchedule(draft.copy(time = it)) })
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (draft.kind == ScheduleKind.Fitting && draft.index != null) {
                LinkButton(stringResource(Res.string.order_fitting_remove), viewModel::removeFitting)
            } else {
                Spacer(Modifier.size(1.dp))
            }
            PrimaryButton(stringResource(Res.string.action_save), viewModel::saveSchedule)
        }
    }
}

/** Barre de statut en 5 étapes : passées en noir, en cours en orange, à venir en gris. */
@Composable
private fun StatusBar(current: OrderStatus, onSelect: (OrderStatus) -> Unit, enabled: Boolean = true) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OrderStatus.entries.forEach { status ->
            val isCurrent = status == current
            val done = status.ordinal < current.ordinal
            Column(
                Modifier
                    .weight(1f)
                    .clickable(enabled = enabled, role = Role.RadioButton) { onSelect(status) }
                    .semantics { selected = isCurrent },
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCurrent -> colors.accent
                                done -> colors.inverse
                                else -> colors.track
                            }
                        )
                )
                BasicText(
                    stringResource(status.label()),
                    modifier = Modifier.padding(top = 8.dp),
                    maxLines = 1,
                    style = type.label13.copy(
                        color = if (isCurrent || done) colors.textPrimary else colors.textTertiary,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, leading: (@Composable () -> Unit)? = null) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(label, modifier = Modifier.weight(1f), style = type.body15.copy(color = colors.textSecondary))
            if (leading != null) {
                leading()
                Spacer(Modifier.size(10.dp))
            }
            BasicText(value, style = type.body15.copy(color = colors.textPrimary))
        }
        Hairline()
    }
}

// ---------------------------------------------------------------- Mesures d'une commande

@Composable
fun EditOrderMeasurementsScreen(viewModel: EditOrderMeasurementsViewModel, onDone: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    val order = state.order ?: return
    val invalid = state.invalidIds
    PageScaffold(
        title = order.title,
        onBack = onBack,
        breadcrumb = listOf(order.clientName, stringResource(Res.string.measures_step)),
        bottomAction = { PrimaryButton(stringResource(Res.string.action_save), viewModel::save, enabled = invalid.isEmpty()) },
    ) {
        if (invalid.isNotEmpty()) {
            BasicText(
                invalidMeasuresMessage(),
                modifier = Modifier.padding(bottom = 12.dp),
                style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textPrimary),
            )
        }
        MeasurementsForm(
            fields = state.fields,
            drafts = state.drafts,
            invalid = invalid,
            collapsed = state.collapsed,
            onToggleZone = viewModel::toggleZone,
            onChange = viewModel::onChange,
            reference = state.client?.measurements.orEmpty(),
        )
        Spacer(Modifier.height(20.dp))
        ChoiceChip(stringResource(Res.string.order_measures_validated), state.validated, viewModel::toggleValidated)
    }
}

// ---------------------------------------------------------------- Tâches (étape 8b)

@Composable
internal fun TaskStatusLabel(status: TaskStatus, onClick: (() -> Unit)? = null) {
    val colors = TelaTheme.colors
    Row(
        Modifier.clip(CircleShape).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (status == TaskStatus.Todo) {
            Box(Modifier.size(8.dp).border(1.5.dp, colors.textTertiary, CircleShape))
        } else {
            Dot(colors.statusNeutral)
        }
        BasicText(
            stringResource(status.label()),
            style = TelaTheme.typography.body15.copy(
                color = if (status == TaskStatus.Cancelled) colors.textTertiary else colors.textPrimary,
                textDecoration = if (status == TaskStatus.Cancelled) TextDecoration.LineThrough else TextDecoration.None,
            ),
        )
    }
}

internal fun TaskStatus.label(): StringResource = when (this) {
    TaskStatus.Todo -> Res.string.task_status_todo
    TaskStatus.InProgress -> Res.string.task_status_in_progress
    TaskStatus.Done -> Res.string.task_status_done
    TaskStatus.Cancelled -> Res.string.task_status_cancelled
}

@Composable
private fun TasksSection(state: OrderDetailState, viewModel: OrderDetailViewModel) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val open = state.tasks.count { !it.archived && !it.status.closed }
    CollapsibleHeader(stringResource(Res.string.tasks_title), state.tasksCollapsed, viewModel::toggleTasks) {
        if (open > 0) BasicText(open.toString(), style = type.body15.copy(color = colors.textPrimary))
    }
    if (state.tasksCollapsed) return
    val tasks = state.visibleTasks
    if (tasks.isEmpty() && !state.showArchived) {
        BasicText(stringResource(if (Session.isOwner) Res.string.tasks_none else Res.string.tasks_none_staff), modifier = Modifier.padding(vertical = 12.dp), style = type.body15.copy(color = colors.textSecondary))
    }
    // L'équipe ne voit que ses tâches : elle les fait avancer, le patron seul les modifie.
    val owner = Session.isOwner
    val canAdvance = owner || Session.permissions.tasks
    tasks.forEach { task ->
        Column(Modifier.fillMaxWidth().clickable(enabled = owner) { viewModel.openTask(task) }) {
            Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(task.title, style = type.body15Medium.copy(color = colors.textPrimary))
                    val due = task.dueDate
                    val detail = buildList {
                        val me = Session.access as? Access.Staff
                        add(
                            state.member(task.assigneeId)?.name
                                ?: me?.name?.takeIf { task.assigneeId == me.memberId }
                                ?: stringResource(Res.string.tasks_nobody)
                        )
                        if (due != null) add(stringResource(Res.string.tasks_due, Format.shortDayDate(due)))
                        if (due != null && due < state.today && !task.status.closed) add(stringResource(Res.string.tasks_late))
                    }.joinToString(" · ")
                    BasicText(detail, style = type.label13.copy(color = colors.textSecondary))
                }
                // Toucher le statut fait avancer la tâche.
                TaskStatusLabel(task.status, onClick = task.status.next?.takeIf { canAdvance }?.let { { viewModel.advanceTask(task) } })
            }
            Hairline()
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        if (owner) Row(
            Modifier.height(44.dp).clip(CircleShape).background(colors.neutral)
                .clickable(role = Role.Button, onClick = viewModel::newTask).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelaIcon(TelaIcons.Plus, colors.textPrimary)
            BasicText(stringResource(Res.string.tasks_add), style = type.body15Medium.copy(color = colors.textPrimary))
        } else Spacer(Modifier.size(1.dp))
        if (state.archivedCount > 0) {
            LinkButton(
                if (state.showArchived) stringResource(Res.string.tasks_hide_archived)
                else stringResource(Res.string.tasks_show_archived, state.archivedCount),
                viewModel::toggleArchived,
            )
        }
    }
}

/** Fiche d'une tâche : quoi, qui, échéance, note ; statut, WhatsApp, archivage pour une tâche existante. */
@Composable
private fun TaskSheet(state: OrderDetailState, draft: TaskDraft, viewModel: OrderDetailViewModel) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val uriHandler = LocalUriHandler.current
    val existing = draft.id != null
    val change = viewModel::updateTask
    BottomSheet(stringResource(if (existing) Res.string.task_edit_title else Res.string.task_new_title), onDismiss = viewModel::closeTask) {
        // Quoi
        SheetLabel(stringResource(Res.string.task_what))
        FlowChips(TaskTypes) { label -> ChoiceChip(label, draft.title == label, { change { it.copy(title = label) } }) }
        LineTextField(
            value = draft.title.takeIf { it !in TaskTypes }.orEmpty(),
            onValueChange = { v -> change { it.copy(title = v.take(60)) } },
            placeholder = stringResource(Res.string.task_what_placeholder),
            textStyle = type.body15,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        )
        // Qui
        SheetLabel(stringResource(Res.string.task_who))
        val team = state.team.filter { it.active || it.id == draft.assigneeId }
        if (team.isEmpty()) {
            BasicText(stringResource(Res.string.task_no_team), style = type.label13.copy(color = colors.textSecondary))
        } else {
            FlowChips(listOf<String?>(null) + team.map { it.id }) { id ->
                ChoiceChip(
                    id?.let { state.member(it)?.name } ?: stringResource(Res.string.tasks_nobody),
                    draft.assigneeId == id,
                    { change { it.copy(assigneeId = id) } },
                )
            }
        }
        // Échéance
        SheetLabel(stringResource(Res.string.task_due))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                draft.dueDate?.let { Format.dayDateTime(it, draft.dueTime) } ?: stringResource(Res.string.task_no_due),
                modifier = Modifier.clip(CircleShape).clickable { change { it.copy(pickingDate = !it.pickingDate) } }.padding(vertical = 6.dp),
                style = type.body17Medium.copy(color = colors.textPrimary, textDecoration = TextDecoration.Underline),
            )
            if (draft.dueDate != null) LinkButton(stringResource(Res.string.task_no_due), { change { it.copy(dueDate = null, pickingDate = false) } })
        }
        if (draft.pickingDate) {
            DateWheel(selected = draft.dueDate ?: state.today, onSelect = { d -> change { it.copy(dueDate = d) } }, from = state.today)
        }
        // Heure limite, seulement avec une échéance.
        if (draft.dueDate != null) {
            Spacer(Modifier.height(12.dp))
            TimeChoice(draft.dueTime, { t -> change { it.copy(dueTime = t) } })
        }
        // Note
        SheetLabel(stringResource(Res.string.task_note))
        LineTextField(
            value = draft.note,
            onValueChange = { v -> change { it.copy(note = v.take(300)) } },
            placeholder = stringResource(Res.string.task_note_placeholder),
            textStyle = type.body15,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        if (existing) {
            SheetLabel(stringResource(Res.string.task_status))
            FlowChips(TaskStatus.entries) { st -> ChoiceChip(stringResource(st.label()), draft.status == st, { change { it.copy(status = st) } }) }
            if (draft.status == TaskStatus.Cancelled) {
                Spacer(Modifier.height(12.dp))
                LabeledField(stringResource(Res.string.task_cancel_reason)) {
                    LineTextField(
                        value = draft.cancelReason,
                        onValueChange = { v -> change { it.copy(cancelReason = v.take(120)) } },
                        placeholder = stringResource(Res.string.task_cancel_reason_placeholder),
                        textStyle = type.body15,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                }
            }
        }
        // Envoyer par WhatsApp au responsable.
        val assignee = state.member(draft.assigneeId)
        if (assignee != null && assignee.phoneNumber.isNotEmpty() && draft.title.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            val message = taskMessage(state, draft)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.height(44.dp).clip(CircleShape).background(colors.neutral)
                        .clickable(role = Role.Button) {
                            runCatching { uriHandler.openUri("https://wa.me/${assignee.phoneNumber.filter(Char::isDigit)}?text=${urlEncode(message)}") }
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(stringResource(Res.string.task_whatsapp), style = type.body15Medium.copy(color = colors.textPrimary))
                }
                if (state.order?.measurements?.isNotEmpty() == true) {
                    ChoiceChip(stringResource(Res.string.task_include_measures), draft.includeMeasurements, { change { it.copy(includeMeasurements = !it.includeMeasurements) } })
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                val task = state.tasks.firstOrNull { it.id == draft.id }
                if (task != null && (task.archived || task.status.closed)) {
                    LinkButton(stringResource(if (task.archived) Res.string.task_unarchive else Res.string.task_archive), viewModel::toggleArchiveTask)
                }
                if (task != null && task.status == TaskStatus.Todo && !task.archived) {
                    LinkButton(stringResource(Res.string.task_delete), viewModel::deleteTask)
                }
            }
            PrimaryButton(stringResource(Res.string.action_save), viewModel::saveTask, enabled = draft.canSave)
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    BasicText(
        text,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary),
    )
}

/** Puces qui passent à la ligne. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> FlowChips(items: List<T>, chip: @Composable (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { chip(it) }
    }
}

/** Message WhatsApp : la tâche, la commande, l'échéance, la note et, au choix, les mesures. */
@Composable
private fun taskMessage(state: OrderDetailState, draft: TaskDraft): String {
    val order = state.order ?: return draft.title
    val lines = mutableListOf("${draft.title} — ${order.title} pour ${order.clientName}")
    draft.dueDate?.let { lines += stringResource(Res.string.task_message_due, Format.shortDayDate(it)) }
    if (draft.note.isNotBlank()) lines += stringResource(Res.string.task_message_note, draft.note.trim())
    if (draft.includeMeasurements && order.measurements.isNotEmpty()) {
        lines += stringResource(Res.string.task_message_measures)
        state.measurementFields.filter { it.id in order.measurements }.forEach { def ->
            lines += "• ${def.name} (${def.code}) : ${Format.measurementWithUnit(order.measurements.getValue(def.id))}"
        }
    }
    return lines.joinToString("\n")
}

/** Encodage d'URL (UTF-8) pour le texte du message. */
internal fun urlEncode(text: String): String = buildString {
    text.encodeToByteArray().forEach { b ->
        val c = b.toInt() and 0xFF
        val ch = c.toChar()
        if (ch.isLetterOrDigit() && c < 128 || ch in "-_.~") append(ch) else append('%').append(c.toString(16).uppercase().padStart(2, '0'))
    }
}
