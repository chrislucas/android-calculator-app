package com.br.persistentcalculator.feature.graph.presentation.screen

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.ui.CollectEffects
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.sampling.DiscontinuityDetector
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import com.br.persistentcalculator.feature.graph.presentation.component.FunctionInputList
import com.br.persistentcalculator.feature.graph.presentation.component.PlotCanvas
import com.br.persistentcalculator.feature.graph.presentation.component.ViewportMotion
import com.br.persistentcalculator.feature.graph.presentation.component.ZoomControls
import com.br.persistentcalculator.feature.graph.presentation.component.rememberViewportMotion
import com.br.persistentcalculator.feature.graph.presentation.effect.GraphUiEffect
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ModeEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceValueUi
import com.br.persistentcalculator.feature.graph.presentation.viewmodel.GraphViewModel
import kotlin.math.sin
import org.koin.androidx.compose.koinViewModel

/** Tela de gráficos (spec 11): liga o ViewModel, os efeitos (animação do viewport, mensagens) e o conteúdo stateless. */
@Composable
internal fun GraphScreen(onNavigateBack: () -> Unit, viewModel: GraphViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val motion = rememberViewportMotion()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    CollectEffects(viewModel.uiEffect) { effect ->
        when (effect) {
            is GraphUiEffect.AnimateViewportTo -> when (val state = viewModel.uiState.value) {
                is GraphUiState.Ready -> motion.animateTo(state.viewport, effect.target, viewModel::onEvent)
                GraphUiState.Loading -> Unit
            }

            is GraphUiEffect.ShowMessage -> snackbarHostState.showSnackbar(resources.getString(effect.messageRes))
        }
    }
    GraphContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
        motion = motion,
    )
}

/** Gráfico e lista de funções: um embaixo do outro no retrato, lado a lado em paisagem. */
@Composable
internal fun GraphContent(
    uiState: GraphUiState,
    onEvent: (GraphUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    motion: ViewportMotion = rememberViewportMotion(),
) {
    when (uiState) {
        GraphUiState.Loading -> Box(
            modifier.fillMaxSize().background(CalculatorTheme.colors.background).testTag(SemanticsTags.GRAPH_LOADING),
        )

        is GraphUiState.Ready -> Box(
            modifier = modifier.fillMaxSize().background(
                CalculatorTheme.colors.background,
            ).imePadding().testTag(SemanticsTags.GRAPH_SCREEN),
        ) {
            Column(Modifier.fillMaxSize()) {
                GraphTopBar(uiState.angleMode, onEvent, onNavigateBack)
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val plot: @Composable (Modifier) -> Unit = { plotModifier -> PlotArea(uiState, onEvent, motion, plotModifier) }
                    val list: @Composable (Modifier) -> Unit = { listModifier ->
                        FunctionInputList(uiState.functions, uiState.canAddFunction, onEvent, listModifier)
                    }
                    val listMaxHeight = maxHeight * GraphLayout.PORTRAIT_LIST_MAX_FRACTION
                    if (maxWidth > maxHeight) {
                        Row(Modifier.fillMaxSize()) {
                            plot(Modifier.weight(GraphLayout.LANDSCAPE_PLOT_WEIGHT).fillMaxHeight())
                            list(Modifier.weight(1f).fillMaxHeight())
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            plot(Modifier.weight(1f).fillMaxWidth())
                            list(Modifier.fillMaxWidth().heightIn(max = listMaxHeight))
                        }
                    }
                }
            }
            SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun PlotArea(state: GraphUiState.Ready, onEvent: (GraphUiEvent) -> Unit, motion: ViewportMotion, modifier: Modifier = Modifier) {
    Box(modifier) {
        PlotCanvas(state.viewport, state.axis, state.plots, state.trace, state.functions, onEvent, motion = motion)
        ZoomControls(onEvent, Modifier.align(Alignment.BottomEnd).padding(12.dp))
    }
}

@Composable
private fun GraphTopBar(angleMode: AngleMode, onEvent: (GraphUiEvent) -> Unit, onNavigateBack: () -> Unit) {
    val angleName = stringResource(if (angleMode == AngleMode.RAD) R.string.cd_radians else R.string.cd_degrees)
    val angleDescription = stringResource(R.string.cd_angle_mode, angleName)
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onNavigateBack, modifier = Modifier.testTag(SemanticsTags.GRAPH_BACK)) {
            Icon(
                painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.navigate_back),
                tint = CalculatorTheme.colors.content,
            )
        }
        Text(stringResource(R.string.graph_title), color = CalculatorTheme.colors.content, fontSize = 20.sp)
        Spacer(Modifier.weight(1f))
        TextButton(
            onClick = { onEvent(ModeEvent.AngleModeToggled) },
            modifier = Modifier.semantics { contentDescription = angleDescription }.testTag(SemanticsTags.GRAPH_ANGLE_MODE),
        ) {
            Text(
                stringResource(
                    if (angleMode ==
                        AngleMode.RAD
                    ) {
                        R.string.rad
                    } else {
                        R.string.deg
                    },
                ),
                color = CalculatorTheme.colors.accent,
                fontSize = 16.sp,
            )
        }
    }
}

private object GraphLayout {
    const val LANDSCAPE_PLOT_WEIGHT = 1.4f
    const val PORTRAIT_LIST_MAX_FRACTION = 0.45f
    const val PREVIEW_SIZE_PX = 400
}

private fun previewState(
    functions: List<FunctionInputUi>,
    plotted: List<Pair<FunctionInputUi, (Double) -> Double>> = emptyList(),
    trace: TraceUi? = null,
): GraphUiState.Ready {
    val viewport = Viewport.standard(aspectRatio = 1.0)
    val sampler = FunctionSampler(DiscontinuityDetector())
    return GraphUiState.Ready(
        functions = functions,
        viewport = viewport,
        plots = plotted.map { (function, f) ->
            PlotUi(
                function.id,
                function.colorIndex,
                function.revision,
                sampler.sample(f, viewport, GraphLayout.PREVIEW_SIZE_PX, GraphLayout.PREVIEW_SIZE_PX),
            )
        },
        axis = AxisUi(AxisTicks.compute(viewport.xMin, viewport.xMax), AxisTicks.compute(viewport.yMin, viewport.yMax)),
        trace = trace,
        angleMode = AngleMode.RAD,
    )
}

private val PreviewSin = FunctionInputUi("a", "sin(x)", 0, isVisible = true, error = null, revision = 1)
private val PreviewSquare = FunctionInputUi("b", "x^2/4", 1, isVisible = true, error = null, revision = 1)
private val PreviewTan = FunctionInputUi("c", "tan(x)", 2, isVisible = true, error = null, revision = 1)

@Preview(name = "Claro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GraphContentEmptyPreview() {
    PersistentCalculatorTheme {
        GraphContent(previewState(listOf(FunctionInputUi("a", "", 0, true, null, 0))), onEvent = {}, onNavigateBack = {})
    }
}

@Preview(name = "Claro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GraphContentThreeFunctionsPreview() {
    PersistentCalculatorTheme {
        GraphContent(
            previewState(
                functions = listOf(PreviewSin, PreviewSquare, PreviewTan),
                plotted = listOf(PreviewSin to ::sin, PreviewSquare to { it * it / 4 }, PreviewTan to { kotlin.math.tan(it) }),
            ),
            onEvent = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Claro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GraphContentErrorPreview() {
    val broken = FunctionInputUi("b", "x^", 1, isVisible = true, error = SyntaxError.MissingOperand(2, isIncomplete = true), revision = 0)
    PersistentCalculatorTheme {
        GraphContent(previewState(listOf(PreviewSin, broken), plotted = listOf(PreviewSin to ::sin)), onEvent = {}, onNavigateBack = {})
    }
}

@Preview(name = "Claro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GraphContentTracePreview() {
    PersistentCalculatorTheme {
        GraphContent(
            previewState(
                functions = listOf(PreviewSin, PreviewSquare),
                plotted = listOf(PreviewSin to ::sin, PreviewSquare to { it * it / 4 }),
                trace = TraceUi(2.0, listOf(TraceValueUi("a", 0, sin(2.0)), TraceValueUi("b", 1, 1.0))),
            ),
            onEvent = {},
            onNavigateBack = {},
        )
    }
}

@Preview(name = "Claro", widthDp = 891, heightDp = 411, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 891, heightDp = 411, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GraphContentLandscapePreview() {
    PersistentCalculatorTheme {
        GraphContent(
            previewState(listOf(PreviewSin, PreviewSquare), plotted = listOf(PreviewSin to ::sin, PreviewSquare to { it * it / 4 })),
            onEvent = {},
            onNavigateBack = {},
        )
    }
}
