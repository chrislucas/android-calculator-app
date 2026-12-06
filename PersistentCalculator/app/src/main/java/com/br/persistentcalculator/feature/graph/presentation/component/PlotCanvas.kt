package com.br.persistentcalculator.feature.graph.presentation.component

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PlotPalette
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.sampling.DiscontinuityDetector
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import com.br.persistentcalculator.feature.graph.domain.viewport.ScreenMapper
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceValueUi
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/** Quantos segmentos as curvas desenhadas têm (testes conferem que a curva saiu sem olhar pixels). */
internal val PlotSegmentCount = SemanticsPropertyKey<Int>("PlotSegmentCount")
internal var SemanticsPropertyReceiver.plotSegmentCount by PlotSegmentCount

/** Quanto da curva menos revelada já aparece (0 a 1; 1 sem curvas): os testes conferem a animação do traçado. */
internal val PlotRevealedFraction = SemanticsPropertyKey<Float>("PlotRevealedFraction")
internal var SemanticsPropertyReceiver.plotRevealedFraction by PlotRevealedFraction

/**
 * Área do gráfico (R2): grade, eixos, rótulos e curvas no fundo do app. O tamanho em pixels vai para o ViewModel
 * (`CanvasSized`), que amostra para ele.
 */
@Composable
internal fun PlotCanvas(
    viewport: Viewport,
    axis: AxisUi,
    plots: List<PlotUi>,
    trace: TraceUi?,
    functions: List<FunctionInputUi>,
    onEvent: (GraphUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    motion: ViewportMotion = rememberViewportMotion(),
) {
    val description = plotDescription(functions, plots, viewport)
    val accessibilityActions = plotAccessibilityActions(onEvent)
    val textMeasurer = rememberTextMeasurer()
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { NumberFormatter(locale) }
    val density = LocalDensity.current
    val themeColors = CalculatorTheme.colors
    val axisStyle = remember(density, themeColors) {
        with(density) {
            AxisStyle(
                gridColor = themeColors.gridLine,
                axisColor = themeColors.axisLine,
                labelStyle = TextStyle(color = themeColors.contentMuted, fontSize = 11.sp),
                lineWidthPx = 1.dp.toPx(),
                labelPaddingPx = 4.dp.toPx(),
                gridFadeStartPx = 8.dp.toPx(),
                gridFadeEndPx = 32.dp.toPx(),
            )
        }
    }
    val curveWidthPx = with(density) { 2.5.dp.toPx() }
    val colors = PlotPalette.colorsFor(themeColors.background)
    val reveal = rememberCurveReveal(plots)
    val traceLineWidthPx = with(density) { 1.5.dp.toPx() }
    val traceDotRadiusPx = with(density) { 5.dp.toPx() }
    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(themeColors.background)
                .onSizeChanged { onEvent(ViewportEvent.CanvasSized(it.width, it.height)) }
                .plotGestures(motion, onEvent)
                .semantics {
                    contentDescription = description
                    customActions = accessibilityActions
                    plotSegmentCount = plots.sumOf { it.segments.size }
                    plotRevealedFraction = plots.minOfOrNull(reveal::fraction) ?: 1f
                }
                .testTag(SemanticsTags.GRAPH_CANVAS),
        ) {
            val mapper = ScreenMapper(viewport, size.width.roundToInt(), size.height.roundToInt())
            drawAxes(axis, mapper, textMeasurer, formatter, axisStyle)
            drawCurves(plots, mapper, colors, curveWidthPx, reveal::fraction)
            trace?.let { drawTrace(it, mapper, colors, axisStyle.axisColor, traceLineWidthPx, traceDotRadiusPx) }
        }
        trace?.let { TraceLabel(it, Modifier.align(Alignment.TopStart).padding(8.dp)) }
    }
}

private object PreviewSizes {
    const val WIDTH_PX = 360
    const val HEIGHT_PX = 240
}

/** Amostra de verdade (domínio da spec 10) para a preview mostrar quebras e eixos reais. */
private fun previewPlot(colorIndex: Int, viewport: Viewport, function: (Double) -> Double) = PlotUi(
    functionId = "f$colorIndex",
    colorIndex = colorIndex,
    revision = 1,
    segments = FunctionSampler(DiscontinuityDetector()).sample(function, viewport, PreviewSizes.WIDTH_PX, PreviewSizes.HEIGHT_PX),
)

private fun previewAxis(viewport: Viewport) = AxisUi(
    x = AxisTicks.compute(viewport.xMin, viewport.xMax),
    y = AxisTicks.compute(viewport.yMin, viewport.yMax, targetCount = 5),
)

@Preview(name = "Claro", widthDp = 360, heightDp = 240, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 360, heightDp = 240, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PlotCanvasThreeFunctionsPreview() {
    val viewport = Viewport.standard(aspectRatio = 240.0 / 360.0)
    PersistentCalculatorTheme {
        PlotCanvas(
            viewport = viewport,
            axis = previewAxis(viewport),
            plots = listOf(previewPlot(0, viewport, ::sin), previewPlot(1, viewport) { it * it / 4 }, previewPlot(2, viewport, ::tan)),
            trace = null,
            functions = emptyList(),
            onEvent = {},
            modifier = Modifier.size(360.dp, 240.dp),
        )
    }
}

@Preview(name = "Claro", widthDp = 360, heightDp = 240, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 360, heightDp = 240, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PlotCanvasEmptyPreview() {
    val viewport = Viewport.standard(aspectRatio = 240.0 / 360.0)
    PersistentCalculatorTheme {
        PlotCanvas(
            viewport = viewport,
            axis = previewAxis(viewport),
            plots = emptyList(),
            trace = null,
            functions = emptyList(),
            onEvent = {},
            modifier = Modifier.size(360.dp, 240.dp),
        )
    }
}

@Preview(name = "Claro", widthDp = 360, heightDp = 240, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 360, heightDp = 240, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PlotCanvasAxesOffScreenPreview() {
    val viewport = Viewport(xMin = 3.0, xMax = 9.0, yMin = 1.5, yMax = 5.5)
    PersistentCalculatorTheme {
        PlotCanvas(
            viewport = viewport,
            axis = previewAxis(viewport),
            plots = listOf(previewPlot(3, viewport) { 1 + it / 2 }),
            trace = null,
            functions = emptyList(),
            onEvent = {},
            modifier = Modifier.size(360.dp, 240.dp),
        )
    }
}

@Preview(name = "Claro", widthDp = 360, heightDp = 240, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 360, heightDp = 240, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PlotCanvasTracePreview() {
    val viewport = Viewport.standard(aspectRatio = 240.0 / 360.0)
    PersistentCalculatorTheme {
        PlotCanvas(
            viewport = viewport,
            axis = previewAxis(viewport),
            plots = listOf(previewPlot(0, viewport, ::sin), previewPlot(1, viewport) { it * it / 4 }),
            trace = TraceUi(x = 2.0, values = listOf(TraceValueUi("f0", 0, sin(2.0)), TraceValueUi("f1", 1, 1.0))),
            functions = emptyList(),
            onEvent = {},
            modifier = Modifier.size(360.dp, 240.dp),
        )
    }
}
