package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.repository.FakeCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.ScientificEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import com.br.persistentcalculator.feature.calculator.presentation.viewmodel.CalculatorViewModel
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class CalculatorContentRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val empty = CalculatorUiState.Ready(expression = "", preview = ResultPreview.None, isResultShown = false)

    private fun setContent(state: CalculatorUiState = empty, onEvent: (CalculatorUiEvent) -> Unit = {}) {
        composeRule.setContent {
            PersistentCalculatorTheme { CalculatorContent(uiState = state, onEvent = onEvent) }
        }
    }

    private fun click(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
    }

    @Test
    fun `given calculator content when shown then display, toolbar and keys are tagged and displayed`() {
        setContent()

        val tags = listOf(
            SemanticsTags.DISPLAY_EXPRESSION, SemanticsTags.DISPLAY_RESULT, SemanticsTags.TOOLBAR_HISTORY, SemanticsTags.TOOLBAR_GRAPH,
            SemanticsTags.TOOLBAR_SCIENTIFIC, SemanticsTags.KEY_BACKSPACE, SemanticsTags.KEY_CLEAR, SemanticsTags.KEY_PARENTHESIS,
            SemanticsTags.KEY_PERCENT, SemanticsTags.KEY_DIVIDE, SemanticsTags.KEY_MULTIPLY, SemanticsTags.KEY_MINUS,
            SemanticsTags.KEY_PLUS, SemanticsTags.KEY_TOGGLE_SIGN, SemanticsTags.KEY_DECIMAL, SemanticsTags.KEY_EQUALS,
        ) + (0..9).map { SemanticsTags.KEY_DIGIT_PREFIX + it }
        tags.forEach { composeRule.onNodeWithTag(it).assertIsDisplayed() }
    }

    @Test
    fun `given symbol keys when inspected then they have spoken descriptions`() {
        setContent()

        composeRule.onNodeWithTag(SemanticsTags.KEY_DIVIDE).assertContentDescriptionEquals("divide")
        composeRule.onNodeWithTag(SemanticsTags.KEY_MINUS).assertContentDescriptionEquals("minus")
        composeRule.onNodeWithTag(SemanticsTags.KEY_TOGGLE_SIGN).assertContentDescriptionEquals("change sign")
        composeRule.onNodeWithTag(SemanticsTags.KEY_BACKSPACE).assertContentDescriptionEquals("Backspace")
        composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_GRAPH).assertContentDescriptionEquals("Graphs")
    }

    @Test
    fun `given result text when inspected then it is a polite live region`() {
        setContent()

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `given every key when clicked then the matching event is sent`() {
        val events = mutableListOf<CalculatorUiEvent>()
        setContent(onEvent = { events += it })

        val expected = linkedMapOf(
            SemanticsTags.KEY_DIGIT_PREFIX + 0 to InputEvent.DigitPressed(0),
            SemanticsTags.KEY_DIGIT_PREFIX + 9 to InputEvent.DigitPressed(9),
            SemanticsTags.KEY_DECIMAL to InputEvent.DecimalPointPressed,
            SemanticsTags.KEY_PLUS to InputEvent.OperatorPressed(BinaryOperator.ADD),
            SemanticsTags.KEY_MINUS to InputEvent.OperatorPressed(BinaryOperator.SUBTRACT),
            SemanticsTags.KEY_MULTIPLY to InputEvent.OperatorPressed(BinaryOperator.MULTIPLY),
            SemanticsTags.KEY_DIVIDE to InputEvent.OperatorPressed(BinaryOperator.DIVIDE),
            SemanticsTags.KEY_PARENTHESIS to InputEvent.ParenthesisPressed,
            SemanticsTags.KEY_PERCENT to InputEvent.PercentPressed,
            SemanticsTags.KEY_TOGGLE_SIGN to InputEvent.ToggleSignPressed,
            SemanticsTags.KEY_CLEAR to EditEvent.ClearPressed,
            SemanticsTags.KEY_BACKSPACE to EditEvent.BackspacePressed,
            SemanticsTags.KEY_EQUALS to CalculatorUiEvent.EqualsPressed,
            SemanticsTags.TOOLBAR_HISTORY to NavigationEvent.HistoryClicked,
            SemanticsTags.TOOLBAR_GRAPH to NavigationEvent.GraphClicked,
            SemanticsTags.TOOLBAR_SCIENTIFIC to ScientificEvent.ScientificPanelToggled,
        )
        expected.keys.forEach(::click)

        assertEquals(expected.values.toList(), events)
    }

    @Test
    fun `given real view model when 7 times 6 is typed then expression and live preview are shown`() {
        val viewModel =
            CalculatorViewModel(
                SavedStateHandle(),
                ExpressionEngine(),
                ExpressionEditor(),
                FakeCalculatorPreferencesRepository(),
                FakeOperationRepository(),
                InMemorySessionOperationLog(),
                Dispatchers.Main,
            )
        composeRule.setContent {
            PersistentCalculatorTheme {
                CalculatorScreen(onNavigateToHistory = {}, onNavigateToGraph = {}, onToggleTheme = {}, viewModel = viewModel)
            }
        }

        click(SemanticsTags.KEY_DIGIT_PREFIX + 7)
        click(SemanticsTags.KEY_MULTIPLY)
        click(SemanticsTags.KEY_DIGIT_PREFIX + 6)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("7×6")
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("42")
    }

    @Test
    fun `given result shown when displayed then it is marked as final and the same value as preview is not`() {
        var state by mutableStateOf<CalculatorUiState>(
            CalculatorUiState.Ready("2+3", ResultPreview.Value(BigDecimal("5")), isResultShown = false),
        )
        composeRule.setContent { PersistentCalculatorTheme { CalculatorContent(uiState = state, onEvent = {}) } }
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        state = CalculatorUiState.Ready("2+3", ResultPreview.Value(BigDecimal("5")), isResultShown = true)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "final result"))
    }

    @Test
    fun `given empty expression when shown then the display shows zero`() {
        setContent()

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("0")
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("")
    }

    @Test
    fun `given final and preview errors when shown then the mapped messages are displayed`() {
        var state by mutableStateOf<CalculatorUiState>(
            CalculatorUiState.Ready("1÷0", ResultPreview.Error(MathError.DivisionByZero, isFinal = false), isResultShown = false),
        )
        composeRule.setContent { PersistentCalculatorTheme { CalculatorContent(uiState = state, onEvent = {}) } }
        val previewText = composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).fetchText()

        state = CalculatorUiState.Ready("1÷0", ResultPreview.Error(MathError.DivisionByZero, isFinal = true), isResultShown = false)
        composeRule.waitForIdle()

        assertEquals("Can't divide by zero", previewText)
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("Can't divide by zero")
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given portuguese locale when shown then numbers and decimal key use the comma`() {
        setContent(CalculatorUiState.Ready("1234.5×2", ResultPreview.Value(BigDecimal("2469")), isResultShown = true))

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("1234,5×2")
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("2.469")
        composeRule.onNodeWithTag(SemanticsTags.KEY_DECIMAL).assertTextEquals(",")
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `given landscape when shown then display and every key fit on screen`() {
        setContent(CalculatorUiState.Ready("2(3+4)×5−8÷2", ResultPreview.Value(BigDecimal(66)), isResultShown = false))

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.KEY_CLEAR).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.KEY_EQUALS).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp", fontScale = 2.0f)
    fun `given 200 percent font when shown then display and every key are still displayed`() {
        setContent(CalculatorUiState.Ready("2(3+4)×5−8÷2", ResultPreview.Value(BigDecimal(66)), isResultShown = false))

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.KEY_CLEAR).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.KEY_EQUALS).assertIsDisplayed()
    }

    private fun SemanticsNodeInteraction.fetchText(): String =
        fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
}
