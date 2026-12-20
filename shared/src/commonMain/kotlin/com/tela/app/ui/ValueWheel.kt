package com.tela.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tela.app.data.Format
import com.tela.app.theme.TelaTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.roundToInt

private val WheelRow = 64.dp
private const val Step = 0.5

/**
 * Sélecteur de mesure qui défile, par pas de 0,5 cm. La valeur au centre est la valeur choisie ;
 * la toucher ouvre la saisie au pavé ([onTapValue]). [text] est la saisie en cours, affichée
 * telle quelle au centre (« 101, » pendant la frappe).
 */
@Composable
fun ValueWheel(
    value: Double?,
    text: String,
    onValue: (Double) -> Unit,
    onTapValue: () -> Unit,
    editing: Boolean,
    modifier: Modifier = Modifier,
    /** Nombre de lignes visibles (impair) : 5 d'ordinaire, 3 quand le pavé est ouvert. */
    rows: Int = 5,
) {
    val colors = TelaTheme.colors
    // Pas de 0,5 cm, ou de ¼ de pouce.
    val Step = Format.wheelStepCm()
    val count = (Format.MAX_MEASURE / Step).toInt()
    fun indexOf(v: Double) = ((v / Step).roundToInt() - 1).coerceIn(0, count - 1)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = indexOf(value ?: 50.0))
    val center by remember { derivedStateOf { listState.firstVisibleItemIndex + if (listState.firstVisibleItemScrollOffset > 0) 1 else 0 } }

    val currentValue by rememberUpdatedState(value)
    val currentOnValue by rememberUpdatedState(onValue)
    LaunchedEffect(listState) {
        // Vrai dès que l'utilisateur fait défiler la roue (et non au positionnement initial).
        var moved = false
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    moved = true
                } else if (moved) {
                    val picked = (center + 1) * Step
                    val now = currentValue
                    if (now == null || abs(picked - now) > 0.01) currentOnValue(picked)
                }
            }
    }
    LaunchedEffect(value) {
        if (value != null && !listState.isScrollInProgress && indexOf(value) != center) listState.scrollToItem(indexOf(value))
    }

    val big = TextStyle(fontFamily = TelaTheme.typography.title30.fontFamily, fontSize = 52.sp, lineHeight = 58.sp, letterSpacing = (-0.03).em)
    Box(modifier.fillMaxWidth().height(WheelRow * rows)) {
        LazyColumn(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState),
            contentPadding = PaddingValues(vertical = WheelRow * (rows / 2)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(count) { index ->
                val v = (index + 1) * Step
                val distance = abs(index - center)
                val isCenter = distance == 0
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(WheelRow)
                        .alpha(if (isCenter) 1f else if (distance == 1) 0.45f else 0.2f)
                        .then(
                            if (isCenter) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTapValue)
                            else Modifier
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Sans valeur, le centre affiche « — » : rien n'est enregistré tant que la
                    // roue n'a pas bougé ou qu'aucune valeur n'est saisie.
                    val shown = when {
                        isCenter && editing -> text.ifEmpty { "0" }
                        isCenter && value == null -> "—"
                        // Valeur entre deux crans (16 ⅛ po sur une roue au ¼) : la valeur exacte,
                        // celle qui sera enregistrée, plutôt que le cran le plus proche.
                        isCenter && value != null && abs(v - value) < Step -> Format.measurement(value)
                        else -> Format.measurement(v)
                    }
                    BasicText(
                        shown,
                        style = if (isCenter) big.copy(color = colors.textPrimary) else TelaTheme.typography.title30.copy(color = colors.textPrimary),
                    )
                    if (isCenter) {
                        // Curseur orange : la valeur se saisit aussi au pavé.
                        Box(Modifier.padding(start = 4.dp).width(3.dp).height(48.dp).background(if (editing) colors.accent else colors.accent.copy(alpha = 0.35f)))
                        BasicText(Format.unitSymbol(), modifier = Modifier.padding(start = 6.dp), style = TelaTheme.typography.title30.copy(color = colors.textSecondary))
                    }
                }
            }
        }
    }
}
