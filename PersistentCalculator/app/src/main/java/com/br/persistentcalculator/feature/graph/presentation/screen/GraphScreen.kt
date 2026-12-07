package com.br.persistentcalculator.feature.graph.presentation.screen

import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.sampling.DiscontinuityDetector
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import com.br.persistentcalculator.feature.graph.presentation.component.ClearGraphsDialog
import com.br.persistentcalculator.feature.graph.presentation.component.CriticalPointCard
import com.br.persistentcalculator.feature.graph.presentation.component.CriticalPointListSheet
import com.br.persistentcalculator.feature.graph.presentation.component.FunctionInputList
import com.br.persistentcalculator.feature.graph.presentation.component.PlotCanvas
import com.br.persistentcalculator.feature.graph.presentation.component.ValueTableSheet
import com.br.persistentcalculator.feature.graph.presentation.component.ViewportMotion
import com.br.persistentcalculator.feature.graph.presentation.component.ZoomControls
import com.br.persistentcalculator.feature.graph.presentation.component.rememberViewportMotion
import com.br.persistentcalculator.feature.graph.presentation.effect.GraphUiEffect
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.AnalysisEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ModeEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TableEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AnalysisUi
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionPointsUi
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceValueUi
import com.br.persistentcalculator.feature.graph.presentation.viewmodel.GraphViewModel
import kotlin.math.sin
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/** Tela de gráficos (specs 11 e 12): liga o ViewModel, os efeitos (animação do viewport, mensagens) e o conteúdo stateless. */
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

/**
 * Gráfico e lista de funções: um embaixo do outro no retrato, lado a lado em paisagem. Por cima, as folhas da lista de
 * pontos e da tabela e a confirmação de **Limpar gráficos** (spec 12). Abrir a lista de pontos é estado só da tela.
 */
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
            var isPointListOpen by rememberSaveable { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            val resources = LocalResources.current
            val onPointCopy: () -> Unit = {
                // A partir do Android 13 o sistema já mostra a confirmação da cópia.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.graph_point_copied)) }
                }
            }
            Column(Modifier.fillMaxSize()) {
                GraphTopBar(uiState.angleMode, uiState.isAnalysisEnabled, onEvent, onNavigateBack)
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val plot: @Composable (Modifier) -> Unit = { plotModifier ->
                        PlotArea(uiState, onEvent, motion, { isPointListOpen = true }, onPointCopy, plotModifier)
                    }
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
            GraphOverlays(uiState, onEvent, isPointListOpen, onPointListDismiss = { isPointListOpen = false })
        }
    }
}

@Composable
private fun GraphOverlays(
    state: GraphUiState.Ready,
    onEvent: (GraphUiEvent) -> Unit,
    isPointListOpen: Boolean,
    onPointListDismiss: () -> Unit,
) {
    val analysis = state.analysis
    if (isPointListOpen && analysis != null) {
        CriticalPointListSheet(
            analysis = analysis,
            onPointClick = { point ->
                onPointListDismiss()
                onEvent(AnalysisEvent.PointListItemClicked(point))
            },
            onDismiss = onPointListDismiss,
        )
    }
    state.table?.let { ValueTableSheet(it, onEvent) }
    if (state.isClearConfirmationVisible) ClearGraphsDialog(onEvent)
}

@Composable
private fun PlotArea(
    state: GraphUiState.Ready,
    onEvent: (GraphUiEvent) -> Unit,
    motion: ViewportMotion,
    onShowPoints: () -> Unit,
    onPointCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        PlotCanvas(
            state.viewport,
            state.axis,
            state.plots,
            state.trace,
            state.functions,
            onEvent,
            analysis = state.analysis,
            motion = motion,
        )
        state.analysis?.let { PointsButton(it, onShowPoints, Modifier.align(Alignment.TopEnd).padding(8.dp)) }
        state.selectedPoint?.let {
            CriticalPointCard(
                point = it,
                onEvent = onEvent,
                onCopy = onPointCopy,
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp).padding(end = GraphLayout.ZOOM_CONTROLS_CLEARANCE),
            )
        }
        ZoomControls(onEvent, Modifier.align(Alignment.BottomEnd).padding(12.dp))
    }
}

/** Abre a lista de pontos (R1.5); diz quantos pontos há para quem usa o leitor de tela. */
@Composable
private fun PointsButton(analysis: AnalysisUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val count = analysis.allPoints.size
    val description = pluralStringResource(R.plurals.cd_graph_points, count, count)
    TextButton(
        onClick = onClick,
        modifier = modifier
            .background(CalculatorTheme.colors.overlaySurface, RoundedCornerShape(50))
            .semantics { contentDescription = description }
            .testTag(SemanticsTags.GRAPH_POINTS_BUTTON),
    ) {
        Icon(
            painterResource(R.drawable.ic_list),
            contentDescription = null,
            tint = CalculatorTheme.colors.content,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "${stringResource(R.string.graph_points)} ($count)",
            color = CalculatorTheme.colors.content,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun GraphTopBar(angleMode: AngleMode, isAnalysisEnabled: Boolean, onEvent: (GraphUiEvent) -> Unit, onNavigateBack: () -> Unit) {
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
        Text(
            text = stringResource(R.string.graph_title),
            color = CalculatorTheme.colors.content,
            fontSize = 20.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        FilterChip(
            selected = isAnalysisEnabled,
            onClick = { onEvent(AnalysisEvent.Toggled) },
            label = { Text(stringResource(R.string.graph_analyze)) },
            colors = FilterChipDefaults.filterChipColors(
                labelColor = CalculatorTheme.colors.content,
                selectedContainerColor = CalculatorTheme.colors.accentContainer,
                selectedLabelColor = CalculatorTheme.colors.content,
            ),
            modifier = Modifier.testTag(SemanticsTags.GRAPH_ANALYZE),
        )
        TextButton(
            onClick = { onEvent(ModeEvent.AngleModeToggled) },
            modifier = Modifier.semantics { contentDescription = angleDescription }.testTag(SemanticsTags.GRAPH_ANGLE_MODE),
        ) {
            Text(
                stringResource(if (angleMode == AngleMode.RAD) R.string.rad else R.string.deg),
                color = CalculatorTheme.colors.accent,
                fontSize = 16.sp,
            )
        }
        GraphMenu(onEvent)
    }
}

/** Menu ⋮: tabela de valores e **Limpar gráficos** (spec 12, R2 e R3.4). */
@Composable
private fun GraphMenu(onEvent: (GraphUiEvent) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isOpen = true }, modifier = Modifier.testTag(SemanticsTags.GRAPH_MENU)) {
            Icon(
                painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.graph_more_options),
                tint = CalculatorTheme.colors.content,
            )
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.graph_value_table)) },
                onClick = {
                    isOpen = false
                    onEvent(TableEvent.Opened)
                },
                modifier = Modifier.testTag(SemanticsTags.GRAPH_MENU_TABLE),
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.graph_clear)) },
                onClick = {
                    isOpen = false
                    onEvent(FunctionEvent.ClearAllClicked)
                },
                modifier = Modifier.testTag(SemanticsTags.GRAPH_MENU_CLEAR),
            )
        }
    }
}

private object GraphLayout {
    const val LANDSCAPE_PLOT_WEIGHT = 1.4f
    const val PORTRAIT_LIST_MAX_FRACTION = 0.45f
    const val PREVIEW_SIZE_PX = 400
    val ZOOM_CONTROLS_CLEARANCE = 60.dp
}

private fun previewState(
    functions: List<FunctionInputUi>,
    plotted: List<Pair<FunctionInputUi, (Double) -> Double>> = emptyList(),
    trace: TraceUi? = null,
    analysis: AnalysisUi? = null,
    selectedPoint: CriticalPointUi? = null,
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
        isAnalysisEnabled = analysis != null,
        analysis = analysis,
        selectedPoint = selectedPoint,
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

@Preview(name = "Claro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Escuro", widthDp = 411, heightDp = 891, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GraphContentAnalysisPreview() {
    val parabola = FunctionInputUi("a", "x^2/4-1", 0, isVisible = true, error = null, revision = 1)
    val minimum = CriticalPointUi(CriticalPointType.MINIMUM, 0.0, -1.0, listOf(0))
    val points =
        listOf(
            CriticalPointUi(CriticalPointType.ROOT, -2.0, 0.0, listOf(0)),
            minimum,
            CriticalPointUi(CriticalPointType.ROOT, 2.0, 0.0, listOf(0)),
        )
    PersistentCalculatorTheme {
        GraphContent(
            previewState(
                functions = listOf(parabola),
                plotted = listOf(parabola to { it * it / 4 - 1 }),
                analysis = AnalysisUi(listOf(FunctionPointsUi("a", 0, points, isTruncated = false)), intersections = emptyList()),
                selectedPoint = minimum,
            ),
            onEvent = {},
            onNavigateBack = {},
        )
    }
}
