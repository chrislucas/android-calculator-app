package com.br.persistentcalculator.core.designsystem.reveal

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Revelação circular com o relógio do Compose pausado (spec 13, R4.1 a R4.4). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
// Gráficos nativos: no modo padrão o Robolectric não cria Bitmap, e a foto do tema antigo é um Bitmap.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CircularThemeRevealRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var switches = 0

    private fun start(capture: suspend (GraphicsLayer) -> ImageBitmap = fakePhoto) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { RevealHarnessContent(capture = capture, onSwitch = { switches++ }) }
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun tapAndStart() {
        composeRule.onNodeWithTag(RevealHarness.TOGGLE).performClick()
        composeRule.mainClock.advanceTimeBy(FRAME_MILLIS * 2)
    }

    @Test
    fun `given light theme when toggled then the circle runs over the new theme already applied`() {
        start()

        tapAndStart()

        assertTrue(composeRule.hostValue(ThemeRevealRunning))
        assertTrue(composeRule.hostValue(ThemeIsDark))
        assertTrue(composeRule.hostValue(ThemeRevealRadiusFraction) < 1f)
    }

    @Test
    fun `given running reveal when half the time passes then the circle is partly open`() {
        start()
        tapAndStart()

        composeRule.mainClock.advanceTimeBy(ThemeRevealTiming.DURATION_MILLIS / 2L)

        val fraction = composeRule.hostValue(ThemeRevealRadiusFraction)
        assertTrue("fração $fraction", fraction > 0f && fraction < 1f)
        assertTrue(composeRule.hostValue(ThemeRevealRunning))
    }

    @Test
    fun `given running reveal when 500 ms pass then it ends covering the screen in the new theme`() {
        start()
        tapAndStart()

        composeRule.mainClock.advanceTimeBy(ThemeRevealTiming.DURATION_MILLIS + FRAME_MILLIS * 2)

        assertFalse(composeRule.hostValue(ThemeRevealRunning))
        assertEquals(1f, composeRule.hostValue(ThemeRevealRadiusFraction), 0f)
        assertTrue(composeRule.hostValue(ThemeIsDark))
    }

    @Test
    fun `given running reveal when tapped again then the second tap is ignored`() {
        start()
        tapAndStart()

        composeRule.onNodeWithTag(RevealHarness.TOGGLE).performClick()
        composeRule.mainClock.advanceTimeBy(ThemeRevealTiming.DURATION_MILLIS + FRAME_MILLIS * 2)

        assertEquals(1, switches)
        assertTrue(composeRule.hostValue(ThemeIsDark))
    }

    @Test
    fun `given finished reveal when tapped again then it switches back`() {
        start()
        tapAndStart()
        composeRule.mainClock.advanceTimeBy(ThemeRevealTiming.DURATION_MILLIS + FRAME_MILLIS * 2)

        tapAndStart()
        composeRule.mainClock.advanceTimeBy(ThemeRevealTiming.DURATION_MILLIS + FRAME_MILLIS * 2)

        assertEquals(2, switches)
        assertFalse(composeRule.hostValue(ThemeIsDark))
    }

    @Test
    fun `given photo failure when toggled then the theme switches without the circle`() {
        start(capture = { error("sem superfície de hardware") })

        tapAndStart()

        assertEquals(1, switches)
        assertTrue(composeRule.hostValue(ThemeIsDark))
        assertFalse(composeRule.hostValue(ThemeRevealRunning))
    }

    private companion object {
        const val FRAME_MILLIS = 16L
    }
}
