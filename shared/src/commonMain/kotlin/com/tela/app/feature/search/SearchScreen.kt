package com.tela.app.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Client
import com.tela.app.data.Format
import com.tela.app.feature.order.SearchPill
import com.tela.app.feature.orders.OrderItem
import com.tela.app.feature.orders.StatusLabel
import com.tela.app.resources.Res
import com.tela.app.resources.action_cancel
import com.tela.app.resources.group_size
import com.tela.app.resources.search_empty
import com.tela.app.resources.search_filter_all
import com.tela.app.resources.search_hint
import com.tela.app.resources.search_placeholder
import com.tela.app.resources.search_section
import com.tela.app.resources.tab_clients
import com.tela.app.resources.tab_orders
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.ChoiceChip
import com.tela.app.ui.Hairline
import com.tela.app.ui.tabBarClearance
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** 06 Recherche. La barre flottante reste affichée, loupe active. */
@Composable
fun SearchScreen(
    onCancel: () -> Unit,
    onOpenClient: (String) -> Unit,
    onOpenOrder: (String) -> Unit,
    onOpenGroup: (String) -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val list = rememberLazyListState()
    // Clavier ouvert à l'arrivée ; refermé dès qu'on fait défiler les résultats.
    LaunchedEffect(Unit) { if (state.query.isEmpty()) focus.requestFocus() }
    LaunchedEffect(list.isScrollInProgress) { if (list.isScrollInProgress) keyboard?.hide() }

    Column(Modifier.fillMaxSize().background(colors.surface).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchPill(
                state.query,
                viewModel::onQuery,
                stringResource(Res.string.search_placeholder),
                modifier = Modifier.weight(1f).focusRequester(focus),
            )
            BasicText(
                stringResource(Res.string.action_cancel),
                modifier = Modifier.clickable(onClick = onCancel).padding(vertical = 12.dp),
                style = type.body15Medium.copy(color = colors.textPrimary),
            )
        }
        Row(
            Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchFilter.entries.forEach { filter ->
                ChoiceChip(filter.label(), state.filter == filter, onClick = { viewModel.onFilter(filter) })
            }
        }
        LazyColumn(
            Modifier.fillMaxSize().imePadding(),
            state = list,
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = tabBarClearance()),
        ) {
            if (state.showClients) {
                item(key = "titre-clients") { SectionTitle(stringResource(Res.string.tab_clients), state.results.clients.size) }
                items(state.results.clients, key = { "client-${it.id}" }) { client ->
                    ClientResult(client, state.highlight, onClick = { onOpenClient(client.id) })
                }
            }
            if (state.showOrders) {
                item(key = "titre-commandes") { SectionTitle(stringResource(Res.string.tab_orders), state.results.orders.size) }
                items(state.results.orders, key = { "commande-${it.key}" }) { item ->
                    OrderResult(
                        item,
                        state.highlight,
                        state.today,
                        onClick = {
                            when (item) {
                                is OrderItem.Single -> onOpenOrder(item.order.id)
                                is OrderItem.Group -> onOpenGroup(item.group.id)
                            }
                        },
                    )
                }
            }
            item(key = "aide") {
                Column(Modifier.padding(top = 16.dp)) {
                    if (state.nothingFound) {
                        BasicText(
                            stringResource(Res.string.search_empty, state.query.trim()),
                            modifier = Modifier.padding(bottom = 8.dp),
                            style = type.body15Medium.copy(color = colors.textPrimary),
                        )
                    }
                    BasicText(stringResource(Res.string.search_hint), style = type.body15.copy(color = colors.textSecondary))
                }
            }
        }
    }
}

@Composable
private fun SearchFilter.label(): String = stringResource(
    when (this) {
        SearchFilter.All -> Res.string.search_filter_all
        SearchFilter.Clients -> Res.string.tab_clients
        SearchFilter.Orders -> Res.string.tab_orders
    }
)

@Composable
private fun SectionTitle(title: String, count: Int) {
    BasicText(
        stringResource(Res.string.search_section, title, count),
        modifier = Modifier.padding(top = 18.dp, bottom = 4.dp),
        style = TelaTheme.typography.label13.copy(color = TelaTheme.colors.textSecondary),
    )
}

@Composable
private fun ClientResult(client: Client, highlight: String, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    ResultRow(
        title = highlighted(client.name, highlight, colors.textPrimary),
        detail = client.phoneNumber.takeIf { it.isNotEmpty() }?.let { AnnotatedString(PhoneRules.display(it)) },
        onClick = onClick,
    )
}

/** « Kaftan en lainage » · « Kossi Agbeko · sam. 17 oct. » ; un groupe : « Groupe de 2 · date ». */
@Composable
private fun OrderResult(item: OrderItem, highlight: String, today: LocalDate, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val (title, who) = when (item) {
        is OrderItem.Single -> item.order.title to item.order.clientName
        is OrderItem.Group -> item.group.name to stringResource(Res.string.group_size, item.members.size)
    }
    val detail = listOfNotNull(who, item.deliveryDate?.let { Format.dayDateWithYear(it, today) }).joinToString(" · ")
    ResultRow(
        title = highlighted(title, highlight, colors.textPrimary),
        detail = highlighted(detail, highlight, colors.textPrimary),
        trailing = { StatusLabel(item.status()) },
        onClick = onClick,
    )
}

@Composable
private fun ResultRow(
    title: AnnotatedString,
    detail: AnnotatedString?,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(title, style = type.body17Medium.copy(color = colors.textPrimary, fontWeight = FontWeight.Normal))
                if (detail != null) BasicText(detail, style = type.body15.copy(color = colors.textSecondary))
            }
            trailing?.invoke()
        }
        Hairline()
    }
}

/** Met en gras chaque passage qui correspond à la recherche (sans tenir compte des accents). */
private fun highlighted(text: String, query: String, color: Color): AnnotatedString =
    buildAnnotatedString {
        append(text)
        SearchText.ranges(text, query).forEach { range ->
            addStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = color), range.first, range.last + 1)
        }
    }
