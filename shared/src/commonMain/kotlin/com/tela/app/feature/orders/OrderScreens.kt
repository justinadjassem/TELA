package com.tela.app.feature.orders

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.tela.app.feature.clients.label
import com.tela.app.feature.measures.MeasurementGrid
import com.tela.app.feature.measures.MeasurementsForm
import com.tela.app.photos.LocalPhoto
import com.tela.app.resources.Res
import com.tela.app.resources.action_save
import com.tela.app.resources.measures_invalid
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
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.CollapsibleHeader
import com.tela.app.ui.Dot
import com.tela.app.ui.FilledIconButton
import com.tela.app.ui.Hairline
import com.tela.app.ui.PageScaffold
import com.tela.app.ui.PrimaryButton
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.tabBarClearance
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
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
            FilledIconButton(TelaIcons.Plus, stringResource(Res.string.order_header), onNewOrder)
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
    PageScaffold(
        title = order.title,
        onBack = onBack,
        headerTitle = stringResource(Res.string.order_detail_header),
        bottomAction = if (next != null) {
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
        StatusBar(order.status, viewModel::setStatus)
        Spacer(Modifier.height(16.dp))
        order.fittingDate?.let {
            DetailRow(
                stringResource(Res.string.order_detail_fitting),
                if (it == state.today) stringResource(Res.string.order_detail_today, Format.shortDayDate(it)) else Format.shortDayDate(it),
            )
        }
        order.deliveryDate?.let {
            DetailRow(
                stringResource(Res.string.order_detail_delivery),
                if (it == state.today) stringResource(Res.string.order_detail_today, Format.shortDayDate(it)) else Format.shortDayDate(it),
            )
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
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(stringResource(Res.string.order_detail_remaining), modifier = Modifier.weight(1f), style = type.body15Medium.copy(color = colors.textPrimary))
                BasicText(Format.amount(order.remainingToPay), style = type.input24.copy(color = colors.textPrimary))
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
            MeasurementGrid(fields.filter { it.id in order.measurements || state.template?.measurementIds?.contains(it.id) == true }, order.measurements, onEdit = onEditMeasurements)
            Spacer(Modifier.height(10.dp))
            val taken = Instant.fromEpochMilliseconds(order.createdAt).toLocalDateTime(TimeZone.currentSystemDefault()).date
            BasicText(stringResource(Res.string.order_detail_units, Format.shortDate(taken)), style = type.label13.copy(color = colors.textSecondary))
        }
    }
}

/** Barre de statut en 5 étapes : passées en noir, en cours en orange, à venir en gris. */
@Composable
private fun StatusBar(current: OrderStatus, onSelect: (OrderStatus) -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OrderStatus.entries.forEach { status ->
            val isCurrent = status == current
            val done = status.ordinal < current.ordinal
            Column(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.RadioButton) { onSelect(status) }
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
                stringResource(Res.string.measures_invalid),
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

