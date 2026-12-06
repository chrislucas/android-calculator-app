package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.ButtonBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PlotPalette
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.feature.graph.domain.viewport.ScreenMapper
import com.br.persistentcalculator.feature.graph.presentation.state.TraceUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceValueUi
import java.math.BigDecimal
import java.math.MathContext

/** Linha vertical no `x` do cursor e um ponto em cada curva onde a função está definida e visível (R4.3). */
internal fun DrawScope.drawTrace(
    trace: TraceUi,
    mapper: ScreenMapper,
    colors: List<Color>,
    lineColor: Color,
    lineWidthPx: Float,
    dotRadiusPx: Float,
) {
    val x = mapper.toScreenX(trace.x).toFloat()
    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), lineWidthPx)
    trace.values.filter { it.y.isFinite() }.forEach { value ->
        val y = mapper.toScreenY(value.y).toFloat()
        if (y in 0f..size.height) drawCircle(colors[value.colorIndex.mod(colors.size)], dotRadiusPx, Offset(x, y))
    }
}

/**
 * Etiqueta do cursor: `x` e `fₙ(x)` de cada função visível, `indefinido` onde ela não está definida. É uma região viva:
 * o leitor de tela anuncia os valores enquanto o dedo anda (R6.3). O rótulo `fₙ` acompanha a cor (a cor nunca é a única
 * pista, R1.4).
 */
@Composable
internal fun TraceLabel(trace: TraceUi, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { NumberFormatter(locale) }
    val colors = PlotPalette.colorsFor(CalculatorBackground)
    Column(
        modifier = modifier
            .background(ButtonBackground.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .testTag(SemanticsTags.GRAPH_TRACE_LABEL),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(
                R.string.graph_trace_x,
                plotValueText(trace.x, formatter) ?: stringResource(R.string.graph_trace_undefined),
            ),
            color = Color.White,
            fontSize = 13.sp,
        )
        trace.values.forEach { value -> TraceValueRow(value, colors, formatter) }
    }
}

@Composable
private fun TraceValueRow(value: TraceValueUi, colors: List<Color>, formatter: NumberFormatter) {
    val text = plotValueText(value.y, formatter) ?: stringResource(R.string.graph_trace_undefined)
    val spoken = stringResource(R.string.cd_function_equals, value.labelNumber.toString(), text)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }) {
        Box(Modifier.size(8.dp).background(colors[value.colorIndex.mod(colors.size)], CircleShape))
        Text(
            text = stringResource(R.string.graph_trace_value, functionLabel(value.labelNumber), text),
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

/** `f₁ … f₆`, com o número em índice subscrito. */
@Composable
internal fun functionLabel(labelNumber: Int): String = stringResource(R.string.graph_function_label, subscript(labelNumber))

internal fun subscript(number: Int): String = number.toString().map { TraceFormat.SUBSCRIPT_DIGITS[it - '0'] }.joinToString("")

/** Valor para leitura (até 6 algarismos significativos, separador do locale); `null` quando não é finito. */
internal fun plotValueText(value: Double, formatter: NumberFormatter): String? =
    value.takeIf { it.isFinite() }?.let { formatter.formatResult(BigDecimal.valueOf(it).round(TraceFormat.PRECISION)) }

private object TraceFormat {
    const val SUBSCRIPT_DIGITS = "₀₁₂₃₄₅₆₇₈₉"
    val PRECISION = MathContext(6)
}

@Preview
@Composable
private fun TraceLabelPreview() {
    PersistentCalculatorTheme {
        TraceLabel(
            TraceUi(
                x = 2.5,
                values = listOf(TraceValueUi("a", 0, 0.598472144), TraceValueUi("b", 1, 6.25), TraceValueUi("c", 2, Double.NaN)),
            ),
        )
    }
}
