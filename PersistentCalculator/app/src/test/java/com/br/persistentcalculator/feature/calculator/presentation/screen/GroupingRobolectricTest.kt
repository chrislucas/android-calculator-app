package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.component.CalculatorDisplay
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Spec 09 na tela: fantasmas, realce do par, descrição para o leitor de tela e o menu do `( )`. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class GroupingRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun typing(expression: String, ghosts: String = "", highlight: IntRange? = null) = CalculatorUiState.Ready(
        expression = expression,
        preview = ResultPreview.Value(BigDecimal(12)),
        isResultShown = false,
        ghostClosings = ghosts,
        highlightedGroupingRange = highlight,
    )

    private fun setDisplay(state: CalculatorUiState.Ready) {
        composeRule.setContent { PersistentCalculatorTheme { CalculatorDisplay(state = state) } }
    }

    private fun setContent(
        state: CalculatorUiState.Ready = CalculatorUiState.Ready(expression = "", preview = ResultPreview.None, isResultShown = false),
        onEvent: (CalculatorUiEvent) -> Unit = {},
    ) {
        composeRule.setContent { PersistentCalculatorTheme { CalculatorContent(uiState = state, onEvent = onEvent) } }
    }

    /** Fantasmas, tecla `( )` e as três opções do menu continuam visíveis (fonte 200% e paisagem). */
    private fun assertGhostsAndMenuAreDisplayed() {
        setContent(typing("2×(3+[4−1×{5+6×(7−8", ghosts = ")}])"))

        expression().assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_GHOST_CLOSINGS).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.KEY_PARENTHESIS).assertIsDisplayed().performTouchInput { longClick() }
        GroupingKind.entries.forEach { composeRule.onNodeWithTag(SemanticsTags.KEY_OPEN_GROUP_PREFIX + it.name).assertIsDisplayed() }
    }

    private fun expression() = composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION)

    /** Intervalos (início, fim exclusivo) com fundo no texto da expressão. */
    private fun highlightedRanges(): List<Pair<Int, Int>> = expression().fetchSemanticsNode().config[SemanticsProperties.Text]
        .single()
        .spanStyles
        .filter { it.item.background != Color.Unspecified }
        .map { it.start to it.end }

    @Test
    fun `given missing closings when shown then they come after the expression hidden from the screen reader`() {
        setDisplay(typing("2×(3+[4−1", ghosts = "])"))

        expression().assertTextEquals("2×(3+[4−1")
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_GHOST_CLOSINGS)
            .assertTextEquals("])")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.HideFromAccessibility))
    }

    @Test
    fun `given missing closings when read by the screen reader then it hears the typed expression and how many are missing`() {
        setDisplay(typing("2×(3+[4−1", ghosts = "])"))

        expression().assertContentDescriptionEquals("2×(3+[4−1, 2 brackets left to close")
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given one missing closing in portuguese when read by the screen reader then the count is singular`() {
        setDisplay(typing("(2,5+1", ghosts = ")"))

        expression().assertContentDescriptionEquals("(2,5+1, falta fechar 1 agrupador")
    }

    @Test
    fun `given balanced expression when shown then there are no ghosts and no extra description`() {
        setDisplay(typing("[2+3]"))

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_GHOST_CLOSINGS).assertDoesNotExist()
        expression().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun `given highlighted pair when shown then only the opening and the closing get a background`() {
        setDisplay(typing("2×(3+[4−1]", ghosts = ")", highlight = 5..9))

        assertEquals(listOf(5 to 6, 9 to 10), highlightedRanges())
    }

    @Test
    fun `given no highlight when shown then nothing gets a background`() {
        setDisplay(typing("2×(3+[4−1]", ghosts = ")"))

        assertEquals(emptyList<Pair<Int, Int>>(), highlightedRanges())
    }

    @Test
    fun `given parenthesis key when tapped then it is the smart parenthesis and long press is announced`() {
        val events = mutableListOf<CalculatorUiEvent>()
        setContent(onEvent = { events += it })

        composeRule.onNodeWithTag(SemanticsTags.KEY_PARENTHESIS)
            .assert(SemanticsMatcher("long click labelled") { it.config[SemanticsActions.OnLongClick].label == "choose bracket" })
            .performClick()

        assertEquals(listOf<CalculatorUiEvent>(InputEvent.ParenthesisPressed), events)
    }

    @Test
    fun `given parenthesis key when long pressed then the menu offers each opening and the choice is sent`() {
        val events = mutableListOf<CalculatorUiEvent>()
        setContent(onEvent = { events += it })

        composeRule.onNodeWithTag(SemanticsTags.KEY_PARENTHESIS).performTouchInput { longClick() }
        GroupingKind.entries.forEach { composeRule.onNodeWithTag(SemanticsTags.KEY_OPEN_GROUP_PREFIX + it.name).assertExists() }
        composeRule.onNodeWithTag(SemanticsTags.KEY_OPEN_GROUP_PREFIX + GroupingKind.BRACKET.name)
            .assertTextEquals("Open square bracket")
            .performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<CalculatorUiEvent>(InputEvent.OpenGroupPressed(GroupingKind.BRACKET)), events)
        composeRule.onNodeWithTag(SemanticsTags.KEY_OPEN_GROUP_PREFIX + GroupingKind.BRACE.name).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp", fontScale = 2.0f)
    fun `given 200 percent font when ghosts are shown and the menu is opened then everything is displayed`() =
        assertGhostsAndMenuAreDisplayed()

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `given landscape when ghosts are shown and the menu is opened then everything is displayed`() = assertGhostsAndMenuAreDisplayed()
}
