package com.tela.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Flèche fine de la maquette (Icône/Flèche droite, Icône/Flèche gauche). */
@Composable
fun ArrowIcon(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    pointsLeft: Boolean = false,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.5.dp.toPx()
        val startX = w * 0.17f
        val endX = w * 0.83f
        val midY = h / 2f
        val head = w * 0.28f
        val tipX = if (pointsLeft) startX else endX
        val headX = if (pointsLeft) tipX + head else tipX - head
        drawLine(color, Offset(startX, midY), Offset(endX, midY), stroke, StrokeCap.Round)
        drawLine(color, Offset(tipX, midY), Offset(headX, midY - head), stroke, StrokeCap.Round)
        drawLine(color, Offset(tipX, midY), Offset(headX, midY + head), stroke, StrokeCap.Round)
    }
}
