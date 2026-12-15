package com.tela.app.ui

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tela.app.data.Format
import com.tela.app.theme.TelaTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.abs

private val RowHeight = 48.dp
private const val VisibleRows = 5

/**
 * Roue de dates (écran 11) : le jour au centre est la date choisie, avec son mois à droite.
 * Les dates vont de [from] à [from] + [days] jours.
 */
@Composable
fun DateWheel(
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    from: LocalDate,
    modifier: Modifier = Modifier,
    days: Int = 365,
) {
    val colors = TelaTheme.colors
    val type = TelaTheme.typography
    val startIndex = from.daysUntil(selected).coerceIn(0, days - 1)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val scope = rememberCoroutineScope()
    val centerIndex by remember { derivedStateOf { listState.firstVisibleItemIndex + if (listState.firstVisibleItemScrollOffset > 0) 1 else 0 } }

    // La date choisie suit la roue quand elle s'arrête.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { (scrolling, _) -> if (!scrolling) onSelect(from.plus(DatePeriod(days = centerIndex))) }
    }
    // Et inversement si la date change d'ailleurs.
    LaunchedEffect(selected) {
        val target = from.daysUntil(selected).coerceIn(0, days - 1)
        if (target != centerIndex && !listState.isScrollInProgress) listState.scrollToItem(target)
    }

    Box(modifier.fillMaxWidth().height(RowHeight * VisibleRows)) {
        LazyColumn(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState),
            contentPadding = PaddingValues(vertical = RowHeight * (VisibleRows / 2)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(days) { index ->
                val date = from.plus(DatePeriod(days = index))
                val distance = abs(index - centerIndex)
                val isCenter = distance == 0
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(RowHeight)
                        .alpha(if (isCenter) 1f else if (distance == 1) 0.6f else 0.35f)
                        .semantics(mergeDescendants = true) {
                            onClick { scope.launch { listState.animateScrollToItem(index) }; true }
                        },
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        Format.shortDay(date),
                        modifier = Modifier.weight(1f),
                        style = (if (isCenter) type.title30 else type.input24).copy(color = colors.textPrimary, textAlign = TextAlign.End),
                    )
                    Box(Modifier.width(18.dp).height(1.5.dp).alpha(if (isCenter) 1f else 0f)) {
                        BasicText("—", style = type.input24.copy(color = colors.textPrimary))
                    }
                    BasicText(
                        if (isCenter || date.day == 1) Format.monthName(date) else "",
                        modifier = Modifier.weight(1f),
                        style = (if (isCenter) type.title30 else type.input24).copy(color = colors.textPrimary),
                    )
                }
            }
        }
    }
}

