package com.br.persistentcalculator.feature.graph.presentation.component

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.PlotSegment
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.AnalysisEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.screen.GraphContent
import com.br.persistentcalculator.feature.graph.presentation.state.AnalysisUi
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionPointsUi
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Marcadores, cartão do ponto e lista de pontos (spec 12, R1.3 a R1.6), com o conteúdo da tela sem ViewModel. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class CriticalPointMarkersRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val viewport = Viewport(-10.0, 10.0, -6.0, 6.0)
    private val parabola = FunctionInputUi("a", "x^2-4", 0, isVisible = true, error = null, revision = 1)
    private val line = FunctionInputUi("b", "x", 1, isVisible = true, error = null, revision = 1)
    private val leftRoot = CriticalPointUi(CriticalPointType.ROOT, -2.0, 0.0, listOf(0))
    private val minimum = CriticalPointUi(CriticalPointType.MINIMUM, 0.0, -4.0, listOf(0))
    private val rightRoot = CriticalPointUi(CriticalPointType.ROOT, 2.0, 0.0, listOf(0))
    private val maximum = CriticalPointUi(CriticalPointType.MAXIMUM, 5.0, 3.0, listOf(1))
    private val intersection = CriticalPointUi(CriticalPointType.INTERSECTION, -1.5, -1.5, listOf(0, 1))
    private val offScreen = CriticalPointUi(CriticalPointType.MAXIMUM, 0.0, 50.0, listOf(1))

    private val analysis = AnalysisUi(
        functions = listOf(
            FunctionPointsUi("a", 0, listOf(leftRoot, minimum, rightRoot), isTruncated = false),
            FunctionPointsUi("b", 1, listOf(maximum, offScreen), isTruncated = true),
        ),
        intersections = listOf(intersection),
    )

    private val events = mutableListOf<GraphUiEvent>()

    private fun state(analysis: AnalysisUi? = this.analysis, selected: CriticalPointUi? = null) = GraphUiState.Ready(
        functions = listOf(parabola, line),
        viewport = viewport,
        plots = listOf(parabola, line).map {
            PlotUi(it.id, it.colorIndex, it.revision, listOf(PlotSegment(doubleArrayOf(-1.0, 1.0), doubleArrayOf(0.0, 0.0))))
        },
        axis = AxisUi(AxisTicks.compute(viewport.xMin, viewport.xMax), AxisTicks.compute(viewport.yMin, viewport.yMax)),
        trace = null,
        angleMode = AngleMode.RAD,
        isAnalysisEnabled = analysis != null,
        analysis = analysis,
        selectedPoint = selected,
    )

    private fun setContent(state: GraphUiState) {
        composeRule.setContent {
            PersistentCalculatorTheme { GraphContent(uiState = state, onEvent = { events += it }, onNavigateBack = {}) }
        }
    }

    private fun canvas() = composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS)

    private fun canvasConfig() = canvas().fetchSemanticsNode().config

    private fun analysisEvents() = events.filterNot { it is ViewportEvent.CanvasSized }

    /** Posição do ponto do mundo em pixels do canvas. */
    private fun screenOf(x: Double, y: Double): Offset {
        val size = canvas().fetchSemanticsNode().size
        return Offset(
            ((x - viewport.xMin) / viewport.width * size.width).toFloat(),
            ((viewport.yMax - y) / viewport.height * size.height).toFloat(),
        )
    }

    private fun tapCanvasAt(position: Offset) {
        canvas().performTouchInput { click(position) }
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_WAIT_MILLIS) // o toque simples espera passar a janela do toque duplo
        composeRule.waitForIdle()
    }

    @Test
    fun `given analysis when shown then each visible point is drawn with the shape of its type and grows in`() {
        setContent(state())
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                CriticalPointType.ROOT,
                CriticalPointType.MINIMUM,
                CriticalPointType.ROOT,
                CriticalPointType.MAXIMUM,
                CriticalPointType.INTERSECTION,
            ),
            canvasConfig()[PlotMarkerTypes],
        )
        assertEquals(1f, canvasConfig()[PlotMarkerScale], 0f)
    }

    @Test
    fun `given analysis turned on when the first frames run then the markers scale up from zero`() {
        composeRule.mainClock.autoAdvance = false
        setContent(state())

        composeRule.mainClock.advanceTimeByFrame()
        val early = canvasConfig()[PlotMarkerScale]
        composeRule.mainClock.advanceTimeBy(MARKER_ANIMATION_MILLIS)

        assert(early < 1f) { "escala no primeiro quadro: $early" }
        assertEquals(1f, canvasConfig()[PlotMarkerScale], 0f)
    }

    @Test
    fun `given no analysis when shown then there are no markers and no points button`() {
        setContent(state(analysis = null))

        assertEquals(emptyList<CriticalPointType>(), canvasConfig()[PlotMarkerTypes])
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINTS_BUTTON).assertDoesNotExist()
    }

    @Test
    fun `given a marker when tapped within 24 dp then its card is requested and a tap elsewhere closes it`() {
        setContent(state())
        val density = composeRule.density.density
        val nearMinimum = screenOf(0.0, -4.0) + Offset(10 * density, 10 * density)

        tapCanvasAt(nearMinimum)
        tapCanvasAt(screenOf(-8.0, 5.0))

        assertEquals(listOf(AnalysisEvent.PointTapped(minimum), AnalysisEvent.PointCardDismissed), analysisEvents())
    }

    @Test
    fun `given a selected point when shown then the card reads it and closes with a 48 dp button`() {
        setContent(state(selected = minimum))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_CARD).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Minimum of function 1: x equals 0, y equals −4").assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_CLOSE).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf<GraphUiEvent>(AnalysisEvent.PointCardDismissed), analysisEvents())
    }

    @Test
    fun `given the card when copy is clicked then the coordinates go to the clipboard`() {
        setContent(state(selected = intersection))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_COPY).performClick()
        composeRule.waitForIdle()

        val clipboard = ApplicationProvider.getApplicationContext<Context>().getSystemService(ClipboardManager::class.java)
        assertEquals("(−1.5, −1.5)", clipboard.primaryClip?.getItemAt(0)?.text.toString())
    }

    @Test
    fun `given analysis when the points button is read then it says how many points there are`() {
        setContent(state())

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINTS_BUTTON).assertContentDescriptionEquals("6 notable points. Show the list")
    }

    @Test
    fun `given the points list when opened then points are grouped by function with the truncation warning`() {
        setContent(state())

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINTS_BUTTON).performClick()

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_LIST).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_ITEM_PREFIX + 1)
            .assertContentDescriptionEquals("Minimum of function 1: x equals 0, y equals −4")
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_ITEM_PREFIX + 5)
            .assertContentDescriptionEquals("Intersection of function 1 and function 2: x equals −1.5, y equals −1.5")
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINTS_TRUNCATED).assertIsDisplayed()
    }

    @Test
    fun `given the points list when an item is clicked then the sheet closes and the graph centers on the point`() {
        setContent(state())
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINTS_BUTTON).performClick()

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_ITEM_PREFIX + 3).assertHeightIsAtLeast(48.dp).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<GraphUiEvent>(AnalysisEvent.PointListItemClicked(maximum)), analysisEvents())
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_LIST).assertDoesNotExist()
    }

    @Test
    fun `given analysis without points when the list is opened then it says the range has none`() {
        setContent(state(analysis = AnalysisUi(listOf(FunctionPointsUi("a", 0, emptyList(), isTruncated = false)), emptyList())))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINTS_BUTTON).performClick()

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINTS_EMPTY).assertIsDisplayed()
    }

    private fun assertPointsButtonAndCardAreShown() {
        listOf(
            SemanticsTags.GRAPH_POINTS_BUTTON,
            SemanticsTags.GRAPH_POINT_CARD,
            SemanticsTags.GRAPH_POINT_COPY,
            SemanticsTags.GRAPH_POINT_CLOSE,
        )
            .forEach { composeRule.onNodeWithTag(it).assertIsDisplayed() }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp", fontScale = 2.0f)
    fun `given font at 200 percent on a narrow phone when a point is selected then the points button and the card fit`() {
        setContent(state(selected = intersection))

        assertPointsButtonAndCardAreShown()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `given landscape when a point is selected then the points button and the card fit`() {
        setContent(state(selected = intersection))

        assertPointsButtonAndCardAreShown()
    }

    private companion object {
        const val DOUBLE_TAP_WAIT_MILLIS = 500L
        const val MARKER_ANIMATION_MILLIS = 400L
    }
}
