package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.domain.editor.ScientificKeyId
import com.br.persistentcalculator.feature.calculator.presentation.component.scientificKeyTag
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.ScientificEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class ScientificKeyboardRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val panelOpen = CalculatorUiState.Ready("", ResultPreview.None, isResultShown = false, isScientificPanelVisible = true)
    private val panelClosed = panelOpen.copy(isScientificPanelVisible = false)

    private val allKeyTags =
        listOf(SemanticsTags.KEY_SECOND, SemanticsTags.KEY_ANGLE_MODE) + ScientificKeyId.entries.map(::scientificKeyTag)

    private fun setContent(state: CalculatorUiState = panelOpen, onEvent: (CalculatorUiEvent) -> Unit = {}) {
        composeRule.setContent {
            PersistentCalculatorTheme { CalculatorContent(uiState = state, onEvent = onEvent) }
        }
    }

    private fun node(tag: String) = composeRule.onNodeWithTag(tag)

    @Test
    fun `given open panel in portrait when shown then all sixteen keys are displayed with 48 dp targets`() {
        setContent()

        assertEquals(16, allKeyTags.size)
        allKeyTags.forEach { tag ->
            node(tag).assertIsDisplayed().assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
        }
    }

    @Test
    fun `given closed panel in portrait when shown then the panel is absent and the toolbar button is not selected`() {
        setContent(panelClosed)

        node(SemanticsTags.SCIENTIFIC_PANEL).assertDoesNotExist()
        node(SemanticsTags.TOOLBAR_SCIENTIFIC).assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    @Test
    fun `given open panel when shown then toolbar button is selected`() {
        setContent()

        node(SemanticsTags.TOOLBAR_SCIENTIFIC).assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
    }

    @Test
    fun `given second function off when shown then primary labels and descriptions are used`() {
        setContent()

        node(scientificKeyTag(ScientificKeyId.SIN)).assertTextEquals("sin").assertContentDescriptionEquals("sine")
        node(scientificKeyTag(ScientificKeyId.LOG)).assertTextEquals("log").assertContentDescriptionEquals("base 10 logarithm")
        node(scientificKeyTag(ScientificKeyId.SQRT)).assertTextEquals("√").assertContentDescriptionEquals("square root")
        node(SemanticsTags.KEY_SECOND).assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    @Test
    fun `given second function on when shown then inverse labels and descriptions replace the primary ones`() {
        setContent(panelOpen.copy(isSecondFunctionActive = true))

        node(scientificKeyTag(ScientificKeyId.SIN)).assertTextEquals("sin⁻¹").assertContentDescriptionEquals("inverse sine")
        node(scientificKeyTag(ScientificKeyId.COS)).assertTextEquals("cos⁻¹").assertContentDescriptionEquals("inverse cosine")
        node(scientificKeyTag(ScientificKeyId.TAN)).assertTextEquals("tan⁻¹").assertContentDescriptionEquals("inverse tangent")
        node(scientificKeyTag(ScientificKeyId.LN)).assertTextEquals("eˣ").assertContentDescriptionEquals("e to the power of x")
        node(scientificKeyTag(ScientificKeyId.LOG)).assertTextEquals("10ˣ").assertContentDescriptionEquals("ten to the power of x")
        node(scientificKeyTag(ScientificKeyId.SQRT)).assertTextEquals("x²").assertContentDescriptionEquals("square")
        node(scientificKeyTag(ScientificKeyId.SQUARE)).assertTextEquals("√").assertContentDescriptionEquals("square root")
        node(scientificKeyTag(ScientificKeyId.PI)).assertTextEquals("π")
        node(SemanticsTags.KEY_SECOND).assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given portuguese locale when second function is on then labels and descriptions are translated`() {
        setContent(panelOpen.copy(isSecondFunctionActive = true, angleMode = AngleMode.RAD))

        node(scientificKeyTag(ScientificKeyId.SIN)).assertTextEquals("sen⁻¹").assertContentDescriptionEquals("arco seno")
        node(scientificKeyTag(ScientificKeyId.LOG)).assertContentDescriptionEquals("dez elevado a x")
        node(scientificKeyTag(ScientificKeyId.FACTORIAL)).assertContentDescriptionEquals("fatorial")
        node(SemanticsTags.KEY_ANGLE_MODE).assertTextEquals("RAD").assertContentDescriptionEquals("modo de ângulo: radianos")
        node(SemanticsTags.DISPLAY_ANGLE_MODE).assertTextEquals("RAD").assertContentDescriptionEquals("modo de ângulo: radianos")
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given portuguese locale when an expression with functions is shown then the display uses sen and tg`() {
        setContent(panelOpen.copy(expression = "sin(30)+tan⁻¹(0.5)"))

        node(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("sen(30)+tg⁻¹(0,5)")
    }

    @Test
    fun `given english locale when an expression with functions is shown then the display keeps sin and tan`() {
        setContent(panelOpen.copy(expression = "sin(30)+tan⁻¹(0.5)"))

        node(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("sin(30)+tan⁻¹(0.5)")
    }

    @Test
    fun `given angle mode when shown then display indicator and key show it`() {
        setContent(panelClosed.copy(angleMode = AngleMode.DEG))

        node(SemanticsTags.DISPLAY_ANGLE_MODE).assertTextEquals("DEG").assertContentDescriptionEquals("angle mode: degrees")
    }

    @Test
    fun `given every scientific key when clicked then the matching event is sent`() {
        val events = mutableListOf<CalculatorUiEvent>()
        setContent(onEvent = { events += it })

        node(SemanticsTags.KEY_SECOND).performClick()
        node(SemanticsTags.KEY_ANGLE_MODE).performClick()
        ScientificKeyId.entries.forEach { node(scientificKeyTag(it)).performClick() }

        val expected = listOf(ScientificEvent.SecondFunctionToggled, ScientificEvent.AngleModeToggled) +
            ScientificKeyId.entries.map(ScientificEvent::KeyPressed)
        assertEquals(expected, events)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `given landscape when panel preference is closed then the panel is still beside the basic keyboard`() {
        setContent(panelClosed)

        allKeyTags.forEach { node(it).assertIsDisplayed() }
        node(SemanticsTags.KEY_EQUALS).assertIsDisplayed()
        node(SemanticsTags.DISPLAY_EXPRESSION).assertIsDisplayed()
        node(SemanticsTags.TOOLBAR_SCIENTIFIC).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp")
    fun `given wide portrait screen when shown then the panel is always beside the basic keyboard`() {
        setContent(panelClosed)

        allKeyTags.forEach { node(it).assertIsDisplayed() }
        node(SemanticsTags.KEY_EQUALS).assertIsDisplayed()
        node(SemanticsTags.TOOLBAR_SCIENTIFIC).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp", fontScale = 2.0f)
    fun `given 200 percent font with open panel when shown then scientific and basic keys are still displayed`() {
        setContent()

        allKeyTags.forEach { node(it).assertIsDisplayed() }
        node(SemanticsTags.KEY_EQUALS).assertIsDisplayed()
    }

    @Test
    fun `given loading state when shown then only the loading surface is shown`() {
        setContent(CalculatorUiState.Loading)

        node(SemanticsTags.CALCULATOR_LOADING).assertExists()
        node(SemanticsTags.DISPLAY_EXPRESSION).assertDoesNotExist()
        node(SemanticsTags.KEY_EQUALS).assertDoesNotExist()
    }
}
