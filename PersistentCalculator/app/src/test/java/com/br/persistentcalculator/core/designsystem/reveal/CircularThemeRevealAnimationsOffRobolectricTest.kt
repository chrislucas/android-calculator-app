package com.br.persistentcalculator.core.designsystem.reveal

import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "Remover animações" (spec 13, R4.5): escala 0 no contexto dos efeitos, como o Compose faz no aparelho. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
// Gráficos nativos: no modo padrão o Robolectric não cria Bitmap, e a foto do tema antigo é um Bitmap.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CircularThemeRevealAnimationsOffRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule(ComposeUiTestConfig(effectContext = NoAnimations))

    private object NoAnimations : MotionDurationScale {
        override val scaleFactor = 0f
    }

    @Test
    fun `given animations off when toggled then the new theme is complete on the next frames`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { RevealHarnessContent(capture = fakePhoto) }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithTag(RevealHarness.TOGGLE).performClick()
        repeat(FRAMES_TO_SETTLE) { composeRule.mainClock.advanceTimeByFrame() }

        assertTrue(composeRule.hostValue(ThemeIsDark))
        assertFalse(composeRule.hostValue(ThemeRevealRunning))
    }

    private companion object {
        /** Toque, foto e um quadro de animação: bem abaixo dos ~31 quadros de 500 ms. */
        const val FRAMES_TO_SETTLE = 4
    }
}
