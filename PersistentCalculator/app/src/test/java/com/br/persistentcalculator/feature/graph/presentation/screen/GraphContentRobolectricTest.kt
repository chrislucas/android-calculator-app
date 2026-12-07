package com.br.persistentcalculator.feature.graph.presentation.screen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.PlotSegment
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ModeEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.event.PanDirection
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceValueUi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tela de gráficos sem ViewModel (spec 11): descrição e ações de acessibilidade, botões, cursor de leitura, layouts. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class GraphContentRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sine = FunctionInputUi("a", "sin(x)", 0, isVisible = true, error = null, revision = 1)
    private val square = FunctionInputUi("b", "x^2", 1, isVisible = true, error = null, revision = 1)
    private val empty = FunctionInputUi("c", "", 2, isVisible = true, error = null, revision = 0)
    private val viewport = Viewport(-10.0, 10.0, -6.0, 6.0)
    private val segment = PlotSegment(doubleArrayOf(-1.0, 0.0, 1.0), doubleArrayOf(1.0, 0.0, 1.0))

    private val events = mutableListOf<GraphUiEvent>()

    private fun state(functions: List<FunctionInputUi>, trace: TraceUi? = null) = GraphUiState.Ready(
        functions = functions,
        viewport = viewport,
        plots = functions.filter { it.revision > 0 }.map { PlotUi(it.id, it.colorIndex, it.revision, listOf(segment)) },
        axis = AxisUi(AxisTicks.compute(viewport.xMin, viewport.xMax), AxisTicks.compute(viewport.yMin, viewport.yMax)),
        trace = trace,
        angleMode = AngleMode.RAD,
    )

    private fun setContent(state: GraphUiState) {
        composeRule.setContent {
            PersistentCalculatorTheme { GraphContent(uiState = state, onEvent = { events += it }, onNavigateBack = {}) }
        }
    }

    private fun canvas() = composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS)

    @Test
    fun `given two drawn functions and an empty one when shown then the canvas describes the drawn ones and the ranges`() {
        setContent(state(listOf(sine, square, empty)))

        canvas().assertContentDescriptionEquals(
            "Graph with 2 functions: function 1 equals sin(x), function 2 equals x^2. x from −10 to 10, y from −6 to 6",
        )
    }

    @Test
    fun `given no drawn function when shown then the canvas says so with the ranges`() {
        setContent(state(listOf(empty)))

        canvas().assertContentDescriptionEquals("Graph with no functions. x from −10 to 10, y from −6 to 6")
    }

    @Test
    fun `given the canvas when its custom actions are performed then each sends its viewport event`() {
        setContent(state(listOf(sine)))
        val actions = canvas().fetchSemanticsNode().config[SemanticsActions.CustomActions]

        assertEquals(
            listOf("Zoom in", "Zoom out", "Move left", "Move right", "Move up", "Move down", "Back to the standard view"),
            actions.map { it.label },
        )
        actions.forEach { action -> assertEquals(true, composeRule.runOnIdle { action.action() }) }
        assertEquals(
            listOf(
                ViewportEvent.ZoomInClicked,
                ViewportEvent.ZoomOutClicked,
                ViewportEvent.AccessibilityPan(PanDirection.LEFT),
                ViewportEvent.AccessibilityPan(PanDirection.RIGHT),
                ViewportEvent.AccessibilityPan(PanDirection.UP),
                ViewportEvent.AccessibilityPan(PanDirection.DOWN),
                ViewportEvent.FitClicked,
            ),
            events.filterNot { it is ViewportEvent.CanvasSized },
        )
    }

    @Test
    fun `given the zoom buttons and the angle toggle when clicked then they send their events and are at least 48 dp`() {
        setContent(state(listOf(sine)))

        listOf(SemanticsTags.GRAPH_ZOOM_IN, SemanticsTags.GRAPH_ZOOM_OUT, SemanticsTags.GRAPH_FIT, SemanticsTags.GRAPH_ANGLE_MODE).forEach {
            composeRule.onNodeWithTag(it).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        }

        assertEquals(
            listOf(ViewportEvent.ZoomInClicked, ViewportEvent.ZoomOutClicked, ViewportEvent.FitClicked, ModeEvent.AngleModeToggled),
            events.filterNot { it is ViewportEvent.CanvasSized },
        )
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_ANGLE_MODE).assertContentDescriptionEquals("angle mode: radians")
    }

    @Test
    fun `given an active trace with an undefined value when shown then the label reads x and each value, undefined for NaN`() {
        setContent(state(listOf(sine, square), trace = TraceUi(2.5, listOf(TraceValueUi("a", 0, 0.5), TraceValueUi("b", 1, Double.NaN)))))

        val label = composeRule.onNodeWithTag(SemanticsTags.GRAPH_TRACE_LABEL, useUnmergedTree = true)
        label.assertIsDisplayed()
        val spoken = composeRule.onNodeWithTag(SemanticsTags.GRAPH_TRACE_LABEL).fetchSemanticsNode().config
        val texts = spoken.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text } +
            spoken.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
        assertEquals(listOf("x = 2.5", "function 1 equals 0.5", "function 2 equals undefined"), texts)
    }

    @Test
    fun `given the canvas when it gets its size then it reports it to the view model`() {
        setContent(state(listOf(sine)))

        composeRule.runOnIdle { assert(events.any { it is ViewportEvent.CanvasSized }) }
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `given landscape when shown then the plot and the function list are side by side`() {
        setContent(state(listOf(sine, square)))

        val plot = canvas().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val field = composeRule.onNodeWithTag(
            SemanticsTags.GRAPH_FUNCTION_FIELD_PREFIX + "a",
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assert(field.left >= plot.right) { "lista ($field) devia estar à direita do gráfico ($plot)" }
    }

    @Test
    fun `given portrait when shown then the function list is below the plot`() {
        setContent(state(listOf(sine, square)))

        val plot = canvas().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val field = composeRule.onNodeWithTag(
            SemanticsTags.GRAPH_FUNCTION_FIELD_PREFIX + "a",
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assert(field.top >= plot.bottom) { "lista ($field) devia estar abaixo do gráfico ($plot)" }
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp", fontScale = 2.0f)
    fun `given font at 200 percent when shown then the plot, the fields, the add button and the zoom controls are visible`() {
        setContent(state(listOf(sine, square)))

        canvas().assertIsDisplayed()
        listOf("a", "b").forEach { composeRule.onNodeWithTag(SemanticsTags.GRAPH_FUNCTION_FIELD_PREFIX + it).assertIsDisplayed() }
        listOf(
            SemanticsTags.GRAPH_ADD_FUNCTION,
            SemanticsTags.GRAPH_ZOOM_IN,
            SemanticsTags.GRAPH_FIT,
            SemanticsTags.GRAPH_ANGLE_MODE,
        ).forEach {
            composeRule.onNodeWithTag(it).assertIsDisplayed()
        }
    }
}
