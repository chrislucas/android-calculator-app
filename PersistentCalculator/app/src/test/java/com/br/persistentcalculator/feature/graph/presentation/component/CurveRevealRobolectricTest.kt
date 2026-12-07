package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.PlotSegment
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Canvas com uma curva de `revision` controlada, para os testes de animação. */
@Composable
internal fun RevealHarness(revision: Int, segmentEnd: Double = 1.0) {
    val viewport = Viewport(-10.0, 10.0, -8.0, 8.0)
    PlotCanvas(
        viewport = viewport,
        axis = AxisUi(AxisTicks.compute(viewport.xMin, viewport.xMax), AxisTicks.compute(viewport.yMin, viewport.yMax)),
        plots = listOf(PlotUi("a", 0, revision, listOf(PlotSegment(doubleArrayOf(-1.0, segmentEnd), doubleArrayOf(0.0, 1.0))))),
        trace = null,
        functions = emptyList(),
        onEvent = {},
    )
}

/** Traçado progressivo e viewport animado com a escala de animação normal (R3.1, R3.2). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class CurveRevealRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var revision by mutableIntStateOf(1)
    private var segmentEnd by mutableDoubleStateOf(1.0)

    private fun revealedFraction() = composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS).fetchSemanticsNode().config[PlotRevealedFraction]

    private fun setContent() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { PersistentCalculatorTheme { RevealHarness(revision, segmentEnd) } }
        composeRule.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `given a new curve when frames pass then it is revealed progressively over 800 ms`() {
        setContent()

        composeRule.mainClock.advanceTimeBy(400)
        val halfway = revealedFraction()
        composeRule.mainClock.advanceTimeBy(500)

        assertTrue("no meio da animação: $halfway", halfway > 0f && halfway < 1f)
        assertEquals(1f, revealedFraction(), 0f)
    }

    @Test
    fun `given a revealed curve when new samples of the same revision arrive then it stays complete`() {
        setContent()
        composeRule.mainClock.advanceTimeBy(1_000)

        segmentEnd = 2.0
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeByFrame()

        assertEquals(1f, revealedFraction(), 0f)
    }

    @Test
    fun `given a revealed curve when its revision changes then it is revealed again`() {
        setContent()
        composeRule.mainClock.advanceTimeBy(1_000)

        revision = 2
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(100)

        assertTrue(revealedFraction() < 1f)
    }

    @Test
    fun `given the viewport animation when it runs then it sends intermediate frames and ends at the target`() {
        val frames = mutableListOf<ViewportEvent.AnimationFrame>()
        val from = Viewport(-10.0, 10.0, -8.0, 8.0)
        val to = Viewport(-5.0, 5.0, -4.0, 4.0)
        lateinit var motion: ViewportMotion
        composeRule.setContent { motion = rememberViewportMotion() }

        composeRule.runOnIdle { motion.animateTo(from, to) { event: GraphUiEvent -> frames += event as ViewportEvent.AnimationFrame } }
        composeRule.mainClock.advanceTimeBy(500)

        assertTrue("quadros: ${frames.size}", frames.size > 2)
        assertTrue("quadros intermediários entre os dois viewports", frames.dropLast(1).all { it.viewport.xMin in -10.0..-5.0 })
        assertEquals(to, frames.last().viewport)
    }
}
