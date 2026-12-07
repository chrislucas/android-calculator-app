package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AnalysisUi
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionPointsUi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** "Remover animações" do sistema (spec 11 R3.4; spec 12 R1.3): escala 0 no contexto dos efeitos, como o Compose faz no aparelho. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class AnimationScaleRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule(ComposeUiTestConfig(effectContext = NoAnimations))

    private object NoAnimations : MotionDurationScale {
        override val scaleFactor = 0f
    }

    @Test
    fun `given animations off when a curve appears then it is complete on the first frame`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { PersistentCalculatorTheme { RevealHarness(revision = 1) } }

        composeRule.mainClock.advanceTimeByFrame()

        assertEquals(1f, revealedFraction(), 0f)
    }

    @Test
    fun `given animations off when the viewport animates then the only frame sent is the target`() {
        val frames = mutableListOf<GraphUiEvent>()
        val from = Viewport(-10.0, 10.0, -8.0, 8.0)
        val to = Viewport(-5.0, 5.0, -4.0, 4.0)
        lateinit var motion: ViewportMotion
        composeRule.setContent { motion = rememberViewportMotion() }

        composeRule.runOnIdle { motion.animateTo(from, to) { frames += it } }
        composeRule.waitForIdle()

        assertEquals(listOf(ViewportEvent.AnimationFrame(to)), frames)
    }

    @Test
    fun `given animations off when markers appear then they are full size on the first frame`() {
        composeRule.mainClock.autoAdvance = false
        val viewport = Viewport(-10.0, 10.0, -8.0, 8.0)
        val root = CriticalPointUi(CriticalPointType.ROOT, 0.0, 0.0, listOf(0))
        composeRule.setContent {
            PersistentCalculatorTheme {
                PlotCanvas(
                    viewport = viewport,
                    axis = AxisUi(AxisTicks.compute(viewport.xMin, viewport.xMax), AxisTicks.compute(viewport.yMin, viewport.yMax)),
                    plots = emptyList(),
                    trace = null,
                    functions = emptyList(),
                    onEvent = {},
                    analysis = AnalysisUi(listOf(FunctionPointsUi("a", 0, listOf(root), isTruncated = false)), emptyList()),
                )
            }
        }

        composeRule.mainClock.advanceTimeByFrame()

        assertEquals(1f, composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS).fetchSemanticsNode().config[PlotMarkerScale], 0f)
    }

    private fun revealedFraction() = composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS).fetchSemanticsNode().config[PlotRevealedFraction]
}
