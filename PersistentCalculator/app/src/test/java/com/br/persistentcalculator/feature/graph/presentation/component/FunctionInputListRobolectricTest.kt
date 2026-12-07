package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Lista de funções (spec 11, R1): atalhos no cursor, erro inline, visibilidade, remover e limite de 6. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class FunctionInputListRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<GraphUiEvent>()

    private fun function(id: String, text: String = "", colorIndex: Int = 0) =
        FunctionInputUi(id, text, colorIndex, isVisible = true, error = null, revision = if (text.isBlank()) 0 else 1)

    private fun setContent(functions: List<FunctionInputUi>) {
        composeRule.setContent {
            PersistentCalculatorTheme { FunctionInputList(functions, functions.size < 6, onEvent = { events += it }) }
        }
    }

    /** Como na tela: o texto do evento volta para a lista. */
    private fun setStatefulContent(initial: FunctionInputUi) {
        composeRule.setContent {
            var function by remember { mutableStateOf(initial) }
            PersistentCalculatorTheme {
                FunctionInputList(listOf(function), canAddFunction = true, onEvent = { event ->
                    events += event
                    if (event is FunctionEvent.TextChanged) function = function.copy(text = event.text)
                })
            }
        }
    }

    private fun field(id: String) = composeRule.onNodeWithTag(SemanticsTags.GRAPH_FUNCTION_FIELD_PREFIX + id)

    @Test
    fun `given no focused field when shown then there are no chips`() {
        setContent(listOf(function("a", "x")))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CHIPS).assertDoesNotExist()
    }

    @Test
    fun `given a focused field with the cursor at the start when a chip is clicked then its text is inserted at the cursor`() {
        setStatefulContent(function("a", "x+1"))
        field("a").performClick()
        field("a").performTextInputSelection(TextRange(0))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CHIP_PREFIX + "sin(").performClick()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CHIP_PREFIX + "π").performClick()

        field("a").assertTextEquals("sin(πx+1", includeEditableText = true)
        assertEquals(
            listOf(FunctionEvent.TextChanged("a", "sin(x+1"), FunctionEvent.TextChanged("a", "sin(πx+1")),
            events.filterIsInstance<FunctionEvent.TextChanged>(),
        )
    }

    @Test
    @Config(qualifiers = "+pt-rBR")
    fun `given portuguese locale when the sine and tangent chips are clicked then they insert sen and tg`() {
        setStatefulContent(function("a", "x"))
        field("a").performClick()
        field("a").performTextInputSelection(TextRange(0))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CHIP_PREFIX + "sin(").performScrollTo().assertTextEquals("sen(").performClick()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CHIP_PREFIX + "tan(").performScrollTo().assertTextEquals("tg(").performClick()

        field("a").assertTextEquals("sen(tg(x", includeEditableText = true)
    }

    @Test
    fun `given the chips when shown then symbols that do not read well have a spoken description`() {
        setContent(listOf(function("a", "x")))
        field("a").performClick()

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CHIP_PREFIX + "√(").assertContentDescriptionEquals("square root")
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CHIP_PREFIX + "^").assertContentDescriptionEquals("power")
    }

    @Test
    fun `given a function with an engine error when shown then the message appears below its field`() {
        setContent(listOf(function("a", "x^").copy(error = SyntaxError.MissingOperand(2, isIncomplete = true))))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_FUNCTION_ERROR_PREFIX + "a", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `given a valid function when shown then there is no error and the field reads its name`() {
        setContent(listOf(function("a", "x^2")))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_FUNCTION_ERROR_PREFIX + "a", useUnmergedTree = true).assertDoesNotExist()
        field("a").assertContentDescriptionEquals("function 1")
    }

    @Test
    fun `given a function when visibility and remove are clicked then they send events for it`() {
        setContent(listOf(function("a", "x"), function("b", "x^2", colorIndex = 1).copy(isVisible = false)))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_FUNCTION_VISIBILITY_PREFIX + "a").assertContentDescriptionEquals("Hide function 1")
            .performClick()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_FUNCTION_VISIBILITY_PREFIX + "b").assertContentDescriptionEquals("Show function 2")
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_FUNCTION_REMOVE_PREFIX + "b").assertContentDescriptionEquals("Remove function 2")
            .performClick()

        assertEquals(listOf(FunctionEvent.VisibilityToggled("a"), FunctionEvent.RemoveClicked("b")), events)
    }

    @Test
    fun `given fewer than 6 functions when add is clicked then it sends the event`() {
        setContent(listOf(function("a")))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_ADD_FUNCTION).performClick()

        assertEquals(listOf(FunctionEvent.AddClicked), events)
    }

    @Test
    fun `given 6 functions when shown then there is no add button`() {
        setContent((0 until 6).map { function("f$it", colorIndex = it) })

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_ADD_FUNCTION).assertDoesNotExist()
    }

    @Test
    fun `given no functions when shown then the empty message appears`() {
        setContent(emptyList())

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_NO_FUNCTIONS).assertIsDisplayed()
    }
}
