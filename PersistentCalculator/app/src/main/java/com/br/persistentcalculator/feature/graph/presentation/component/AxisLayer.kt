package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.feature.graph.domain.model.AxisTick
import com.br.persistentcalculator.feature.graph.domain.viewport.ScreenMapper
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi

/**
 * Grade leve em cada marca, eixos `x` e `y` quando o 0 está na tela e rótulos das marcas (R2.1). Com o eixo fora da tela,
 * os rótulos ficam presos à borda mais próxima. O "0" sai uma vez só, junto do eixo `x`.
 */
internal fun DrawScope.drawAxes(
    axis: AxisUi,
    mapper: ScreenMapper,
    textMeasurer: TextMeasurer,
    formatter: NumberFormatter,
    style: AxisStyle,
) {
    val xTicks = axis.x.ticks.map { it to mapper.toScreenX(it.value).toFloat() }
    val yTicks = axis.y.ticks.map { it to mapper.toScreenY(it.value).toFloat() }
    xTicks.forEach { (_, x) -> drawLine(style.gridColor, Offset(x, 0f), Offset(x, size.height), style.lineWidthPx) }
    yTicks.forEach { (_, y) -> drawLine(style.gridColor, Offset(0f, y), Offset(size.width, y), style.lineWidthPx) }

    val axisY = mapper.toScreenY(0.0).toFloat()
    val axisX = mapper.toScreenX(0.0).toFloat()
    if (axisY in 0f..size.height) drawLine(style.axisColor, Offset(0f, axisY), Offset(size.width, axisY), style.lineWidthPx)
    if (axisX in 0f..size.width) drawLine(style.axisColor, Offset(axisX, 0f), Offset(axisX, size.height), style.lineWidthPx)

    xTicks.forEach { (tick, x) ->
        val layout = textMeasurer.measure(axisLabel(tick, formatter), style.labelStyle)
        val left = (x + style.labelPaddingPx).coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
        val top = (axisY + style.labelPaddingPx).coerceIn(style.labelPaddingPx, size.height - layout.size.height - style.labelPaddingPx)
        drawText(layout, topLeft = Offset(left, top))
    }
    yTicks.filter { (tick, _) -> tick.value != 0.0 }.forEach { (tick, y) ->
        val layout = textMeasurer.measure(axisLabel(tick, formatter), style.labelStyle)
        val left = (axisX + style.labelPaddingPx).coerceIn(style.labelPaddingPx, size.width - layout.size.width - style.labelPaddingPx)
        val top = (y - layout.size.height - style.labelPaddingPx).coerceIn(0f, (size.height - layout.size.height).coerceAtLeast(0f))
        drawText(layout, topLeft = Offset(left, top))
    }
}

/** Rótulo canônico do domínio (`-2.5`, `2E6`) com o separador decimal do locale e o sinal de menos tipográfico. */
internal fun axisLabel(tick: AxisTick, formatter: NumberFormatter): String =
    formatter.formatExpression(tick.label).replace(AxisLabelSymbols.ASCII_MINUS, AxisLabelSymbols.MINUS_SIGN)

private object AxisLabelSymbols {
    const val ASCII_MINUS = '-'
    const val MINUS_SIGN = '−'
}
