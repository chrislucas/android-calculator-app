package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ContinuationUi
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Aviso "continuando de …" acima do visor (spec 08, R1.6). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class ContinuationBannerRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<CalculatorUiEvent>()

    private fun setContent(continuation: ContinuationUi?) {
        val state = CalculatorUiState.Ready("5×", ResultPreview.None, isResultShown = false, continuation = continuation)
        composeRule.setContent {
            PersistentCalculatorTheme { CalculatorContent(uiState = state, onEvent = { events += it }) }
        }
    }

    @Test
    fun `given continuation when shown then it reads the parent expression and result above the display`() {
        setContent(ContinuationUi("2+3", BigDecimal(5)))

        composeRule.onNodeWithText("Continuing from 2+3 = 5").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given Portuguese locale when shown then the decimal comma and result grouping follow the locale`() {
        setContent(ContinuationUi("1234.5×2", BigDecimal("2469")))

        composeRule.onNodeWithText("Continuando de 1234,5×2 = 2.469").assertIsDisplayed()
    }

    @Test
    fun `given continuation when discard is clicked then the event is sent from a 48 dp button with a spoken label`() {
        setContent(ContinuationUi("2+3", BigDecimal(5)))

        composeRule.onNodeWithTag(SemanticsTags.CONTINUATION_DISCARD)
            .assertContentDescriptionEquals("Stop continuing")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(listOf<CalculatorUiEvent>(EditEvent.DiscardContinuationPressed), events)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp")
    fun `given landscape when continuing then the banner is shown too`() {
        setContent(ContinuationUi("2+3", BigDecimal(5)))

        composeRule.onNodeWithTag(SemanticsTags.CONTINUATION_BANNER).assertIsDisplayed()
    }

    @Test
    fun `given no continuation when shown then there is no banner`() {
        setContent(null)

        composeRule.onNodeWithTag(SemanticsTags.CONTINUATION_BANNER).assertDoesNotExist()
    }
}
