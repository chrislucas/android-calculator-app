package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TraceEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Gestos do gráfico (spec 11, R4, R3.3): o que cada gesto manda para o ViewModel. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class PlotGesturesRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<GraphUiEvent>()

    @Before
    fun setUp() {
        val viewport = Viewport(-10.0, 10.0, -8.0, 8.0)
        composeRule.setContent {
            PersistentCalculatorTheme {
                PlotCanvas(
                    viewport = viewport,
                    axis = AxisUi(AxisTicks.compute(viewport.xMin, viewport.xMax), AxisTicks.compute(viewport.yMin, viewport.yMax)),
                    plots = emptyList(),
                    trace = null,
                    functions = emptyList(),
                    onEvent = { events += it },
                )
            }
        }
        composeRule.runOnIdle { events.clear() }
    }

    private fun canvas() = composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS)

    private fun transforms() = events.filterIsInstance<ViewportEvent.Transformed>()

    @Test
    fun `given a drag when the finger moves then the viewport is moved while the finger is down`() {
        canvas().performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-20f, 0f)) }
        }
        composeRule.waitForIdle()

        val pan = transforms().fold(Offset.Zero) { total, event -> total + event.panPx }
        assertTrue("arraste: $pan", pan.x < -100f && pan.y == 0f)
        assertTrue(transforms().all { it.zoom == 1f })
        canvas().performTouchInput { up() }
    }

    @Test
    fun `given a quick drag when released then inertia keeps moving the viewport`() {
        canvas().performTouchInput { swipe(center, center + Offset(-300f, 0f), durationMillis = 100) }
        val duringGesture = transforms().size
        composeRule.mainClock.advanceTimeBy(500)

        assertTrue("eventos depois de soltar: ${transforms().size - duringGesture}", transforms().size > duringGesture)
    }

    @Test
    fun `given a pinch when fingers spread then the viewport zooms in at the centroid and there is no inertia`() {
        canvas().performTouchInput {
            pinch(
                center - Offset(50f, 0f),
                center - Offset(200f, 0f),
                center + Offset(50f, 0f),
                center + Offset(200f, 0f),
                durationMillis = 300,
            )
        }
        composeRule.waitForIdle()
        val afterPinch = transforms().size
        composeRule.mainClock.advanceTimeBy(500)

        val zoom = transforms().fold(1f) { total, event -> total * event.zoom }
        assertTrue("zoom acumulado: $zoom", zoom > 2f)
        assertEquals(afterPinch, transforms().size)
    }

    @Test
    fun `given a double tap when done then the view model is asked to zoom in at that point`() {
        canvas().performTouchInput { doubleClick(center) }
        composeRule.waitForIdle()

        assertEquals(1, events.filterIsInstance<ViewportEvent.DoubleTapped>().size)
        assertTrue(transforms().isEmpty())
    }

    @Test
    fun `given a long press and drag when done then the trace starts, follows the finger and ends, without moving the viewport`() {
        canvas().performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(5) { moveBy(Offset(30f, 0f)) }
            up()
        }
        composeRule.waitForIdle()

        val trace = events.filterIsInstance<TraceEvent>()
        assertTrue(trace.first() is TraceEvent.Started)
        assertTrue(trace.count { it is TraceEvent.Moved } >= 1)
        assertEquals(TraceEvent.Ended, trace.last())
        assertTrue(transforms().isEmpty())
    }

    @Test
    fun `given a mouse wheel when scrolled up and down then it zooms in and out at the pointer`() {
        canvas().performMouseInput {
            moveTo(center + Offset(40f, 0f))
            scroll(-1f)
            scroll(1f)
        }
        composeRule.waitForIdle()

        val (zoomIn, zoomOut) = transforms()
        assertTrue("rolar para cima aproxima: ${zoomIn.zoom}", zoomIn.zoom > 1f)
        assertTrue("rolar para baixo afasta: ${zoomOut.zoom}", zoomOut.zoom < 1f)
        assertEquals(1f, zoomIn.zoom * zoomOut.zoom, 1e-5f)
        assertEquals(Offset.Zero, zoomIn.panPx)
        assertEquals(zoomIn.centroidPx, zoomOut.centroidPx)
    }
}
