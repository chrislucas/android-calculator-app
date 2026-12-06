package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** "Remover animações" do sistema (R3.4): escala 0 no contexto dos efeitos, como o Compose faz no aparelho. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class AnimationScaleRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule(effectContext = NoAnimations)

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

    private fun revealedFraction() = composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS).fetchSemanticsNode().config[PlotRevealedFraction]
}
