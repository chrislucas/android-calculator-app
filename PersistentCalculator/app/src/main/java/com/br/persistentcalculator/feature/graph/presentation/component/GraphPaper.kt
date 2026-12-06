package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import kotlin.math.ceil
import kotlin.math.floor

/** Desenha os níveis de [gridLevels] nos dois eixos, do mais fino para o mais grosso. */
internal fun DrawScope.drawGraphPaper(viewport: Viewport, color: Color, lineWidthPx: Float, fadeStartPx: Float, fadeEndPx: Float) {
    val xPxPerUnit = size.width / viewport.width
    val yPxPerUnit = size.height / viewport.height
    gridLevels(xPxPerUnit, size.width, fadeStartPx, fadeEndPx).forEach { level ->
        val lineColor = color.copy(alpha = color.alpha * level.alpha)
        multiples(level.step, viewport.xMin, viewport.xMax) { x ->
            val px = ((x - viewport.xMin) * xPxPerUnit).toFloat()
            drawLine(lineColor, Offset(px, 0f), Offset(px, size.height), lineWidthPx)
        }
    }
    gridLevels(yPxPerUnit, size.height, fadeStartPx, fadeEndPx).forEach { level ->
        val lineColor = color.copy(alpha = color.alpha * level.alpha)
        multiples(level.step, viewport.yMin, viewport.yMax) { y ->
            val px = ((viewport.yMax - y) * yPxPerUnit).toFloat()
            drawLine(lineColor, Offset(0f, px), Offset(size.width, px), lineWidthPx)
        }
    }
}

/** Cada múltiplo inteiro de [step] em `[min, max]`, calculado a partir do índice para não acumular erro. */
private inline fun multiples(step: Double, min: Double, max: Double, action: (Double) -> Unit) {
    val first = ceil(min / step).toLong()
    val last = floor(max / step).toLong()
    for (index in first..last) action(index * step)
}
