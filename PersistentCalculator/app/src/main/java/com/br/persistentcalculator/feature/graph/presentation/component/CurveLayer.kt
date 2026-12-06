package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import com.br.persistentcalculator.feature.graph.domain.model.PlotSegment
import com.br.persistentcalculator.feature.graph.domain.viewport.ScreenMapper
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi

/**
 * Curvas (R2.1, R2.3): um `Path` por segmento, mapeado do mundo para a tela com o viewport atual. Entre segmentos não há
 * linha: é assim que a quebra de uma descontinuidade aparece. [revealedFraction] (0 a 1) recorta a curva da esquerda para a
 * direita, para a animação do traçado (R3.1).
 */
internal fun DrawScope.drawCurves(
    plots: List<PlotUi>,
    mapper: ScreenMapper,
    colors: List<Color>,
    strokeWidthPx: Float,
    revealedFraction: (PlotUi) -> Float = { 1f },
) {
    val stroke = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    plots.forEach { plot ->
        val fraction = revealedFraction(plot).coerceIn(0f, 1f)
        if (fraction <= 0f) return@forEach
        val color = colors[plot.colorIndex.mod(colors.size)]
        clipRect(right = size.width * fraction) {
            plot.segments.forEach { segment -> drawPath(segment.toPath(mapper), color, style = stroke) }
        }
    }
}

private fun PlotSegment.toPath(mapper: ScreenMapper): Path = Path().apply {
    moveTo(mapper.toScreenX(xs[0]).toFloat(), mapper.toScreenY(ys[0]).toFloat())
    for (index in 1 until size) lineTo(mapper.toScreenX(xs[index]).toFloat(), mapper.toScreenY(ys[index]).toFloat())
}
