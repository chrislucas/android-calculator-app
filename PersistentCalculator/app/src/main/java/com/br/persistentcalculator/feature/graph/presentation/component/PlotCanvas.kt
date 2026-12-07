package com.br.persistentcalculator.feature.graph.presentation.component

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.unit.IntSize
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
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.AnalysisEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AnalysisUi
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
 * (`CanvasSized`), que amostra para ele. Com a [analysis] (spec 12), os marcadores dos pontos notáveis ficam sobre as curvas;
 * um toque a até 24 dp de um marcador abre o cartão dele, e um toque fora fecha o cartão.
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
    analysis: AnalysisUi? = null,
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
    val markerStyle = remember(density, themeColors) {
        with(density) {
            MarkerStyle(
                radiusPx = 5.dp.toPx(),
                haloPx = 2.dp.toPx(),
                outlinePx = 2.dp.toPx(),
                hitRadiusPx = 24.dp.toPx(),
                halo = themeColors.background,
            )
        }
    }
    val points = analysis?.allPoints.orEmpty()
    val markerScale = rememberMarkerScale(isShown = analysis != null)
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val currentPoints by rememberUpdatedState(points)
    val currentViewport by rememberUpdatedState(viewport)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val onTap: (Offset) -> Unit = remember {
        { position ->
            val mapper = ScreenMapper(currentViewport, canvasSize.width.coerceAtLeast(1), canvasSize.height.coerceAtLeast(1))
            val tapped = tappedPoint(
                currentPoints,
                mapper,
                position,
                markerStyle.hitRadiusPx,
                canvasSize.width.toFloat(),
                canvasSize.height.toFloat(),
            )
            when {
                tapped != null -> currentOnEvent(AnalysisEvent.PointTapped(tapped))
                currentPoints.isNotEmpty() -> currentOnEvent(AnalysisEvent.PointCardDismissed)
            }
        }
    }
    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(themeColors.background)
                .onSizeChanged {
                    canvasSize = it
                    onEvent(ViewportEvent.CanvasSized(it.width, it.height))
                }
                .plotGestures(motion, onEvent, onTap)
                .semantics {
                    contentDescription = description
                    customActions = accessibilityActions
                    plotSegmentCount = plots.sumOf { it.segments.size }
                    plotRevealedFraction = plots.minOfOrNull(reveal::fraction) ?: 1f
                    plotMarkerTypes = visibleMarkers(
                        points,
                        ScreenMapper(viewport, canvasSize.width.coerceAtLeast(1), canvasSize.height.coerceAtLeast(1)),
                        canvasSize.width.toFloat(),
                        canvasSize.height.toFloat(),
                    ).map { it.first.type }
                    plotMarkerScale = markerScale
                }
                .testTag(SemanticsTags.GRAPH_CANVAS),
        ) {
            val mapper = ScreenMapper(viewport, size.width.roundToInt(), size.height.roundToInt())
            drawAxes(axis, mapper, textMeasurer, formatter, axisStyle)
            drawCurves(plots, mapper, colors, curveWidthPx, reveal::fraction)
            drawCriticalPoints(points, mapper, colors, markerStyle, markerScale)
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
