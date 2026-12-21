package com.tela.app.feature.clients

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tela.app.auth.PhoneRules
import com.tela.app.data.Format
import com.tela.app.resources.Res
import com.tela.app.resources.clients_add
import com.tela.app.resources.clients_empty
import com.tela.app.resources.clients_order_line
import com.tela.app.resources.tab_clients
import com.tela.app.theme.TelaTheme
import com.tela.app.ui.Dot
import com.tela.app.ui.FilledIconButton
import com.tela.app.ui.Hairline
import com.tela.app.ui.TelaIcons
import com.tela.app.ui.tabBarClearance
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** 19 Clients */
@Composable
fun ClientsScreen(
    onAddClient: () -> Unit,
    onOpenClient: (String) -> Unit,
    viewModel: ClientsViewModel = koinViewModel(),
) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    val colors = TelaTheme.colors
    Column(Modifier.fillMaxSize().background(colors.surface).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                stringResource(Res.string.tab_clients),
                modifier = Modifier.weight(1f),
                style = TelaTheme.typography.title30.copy(color = colors.textPrimary),
            )
            if (com.tela.app.data.Session.permissions.orders) FilledIconButton(TelaIcons.Plus, stringResource(Res.string.clients_add), onAddClient)
        }
        val list = rows
        when {
            list == null -> Unit
            list.isEmpty() -> BasicText(
                stringResource(Res.string.clients_empty),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                style = TelaTheme.typography.body15.copy(color = colors.textSecondary),
            )
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = tabBarClearance()),
            ) {
                items(list, key = { it.client.id }) { row ->
                    ClientListRow(row, onClick = { onOpenClient(row.client.id) })
                }
            }
        }
    }
}

@Composable
private fun ClientListRow(row: ClientRow, onClick: () -> Unit) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(row.client.name, style = type.body15Medium.copy(color = colors.textPrimary))
                val order = row.currentOrder
                if (order != null) {
                    val line = order.deliveryDate?.let {
                        stringResource(Res.string.clients_order_line, order.title, Format.longDate(it))
                    } ?: order.title
                    BasicText(line, style = type.label13.copy(color = colors.textSecondary))
                }
                if (row.client.phoneNumber.isNotEmpty()) {
                    BasicText(
                        PhoneRules.display(row.client.phoneNumber),
                        style = type.label13.copy(color = colors.textSecondary),
                    )
                }
            }
            if (row.currentOrder != null) {
                Spacer(Modifier.padding(start = 12.dp))
                Dot(colors.accent)
            }
        }
        Hairline()
    }
}
