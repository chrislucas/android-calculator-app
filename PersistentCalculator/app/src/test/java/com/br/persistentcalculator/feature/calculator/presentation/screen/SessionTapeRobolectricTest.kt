package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent.HistoryEditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.TapeEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import com.br.persistentcalculator.feature.calculator.presentation.state.TapeEntryUi
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Fita da sessão e botões de desfazer/refazer na tela (spec 06, R2, R3.4). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class SessionTapeRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val threeEntries = listOf(
        TapeEntryUi(10L, "2+3", BigDecimal(5)),
        TapeEntryUi(20L, "5×4", BigDecimal(20)),
        TapeEntryUi(30L, "1.5×2", BigDecimal(3)),
    )

    private fun state(
        tape: List<TapeEntryUi> = threeEntries,
        canUndo: Boolean = false,
        canRedo: Boolean = false,
        isScientificPanelVisible: Boolean = false,
    ) = CalculatorUiState.Ready(
        expression = "7",
        preview = ResultPreview.None,
        isResultShown = false,
        isScientificPanelVisible = isScientificPanelVisible,
        canUndo = canUndo,
        canRedo = canRedo,
        tape = tape,
    )

    private val events = mutableListOf<CalculatorUiEvent>()

    private fun setContent(uiState: CalculatorUiState.Ready) {
        composeRule.setContent {
            PersistentCalculatorTheme { CalculatorContent(uiState = uiState, onEvent = { events += it }) }
        }
    }

    private fun entry(timestamp: Long) =
        composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE_ENTRY_PREFIX + timestamp, useUnmergedTree = true)

    @Test
    fun `given tape when shown then each entry reads expression equals result with 48 dp rows`() {
        // Duas linhas cabem inteiras (a fita mostra ~2,5 e desce até a mais nova).
        setContent(state(tape = threeEntries.drop(1)))

        entry(20L).assertIsDisplayed().assertTextEquals("5×4 = 20").assertHeightIsAtLeast(48.dp)
        entry(30L).assertIsDisplayed().assertTextEquals("1.5×2 = 3").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `given many entries when shown then the list is scrolled to the newest at the bottom`() {
        setContent(state(tape = (1L..20L).map { TapeEntryUi(it, "$it+0", BigDecimal(it)) }))
        composeRule.waitForIdle()

        entry(20L).assertIsDisplayed()
        entry(1L).assertIsNotDisplayed()
    }

    @Test
    fun `given tape entry when clicked then its key is sent`() {
        setContent(state())

        entry(20L).performClick()

        assertEquals(listOf<CalculatorUiEvent>(TapeEvent.EntryClicked(20L)), events)
    }

    @Test
    fun `given empty tape when shown then it takes no space`() {
        setContent(state(tape = emptyList()))

        composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE).assertDoesNotExist()
    }

    @Test
    fun `given nothing to undo or redo when shown then both buttons are disabled`() {
        setContent(state())

        composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_UNDO).assertIsNotEnabled().assertContentDescriptionEquals("Undo")
        composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_REDO).assertIsNotEnabled().assertContentDescriptionEquals("Redo")
    }

    @Test
    fun `given undo and redo available when clicked then the events are sent`() {
        setContent(state(canUndo = true, canRedo = true))

        composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_UNDO).assertIsEnabled().assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_REDO).assertIsEnabled().performClick()

        assertEquals(listOf<CalculatorUiEvent>(HistoryEditEvent.UndoPressed, HistoryEditEvent.RedoPressed), events)
    }

    @Test
    fun `given tall portrait with the scientific panel open when shown then the tape stays expanded`() {
        setContent(state(isScientificPanelVisible = true))

        composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE_TOGGLE).assertDoesNotExist()
        entry(30L).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h560dp")
    fun `given short portrait with the scientific panel open when shown then the tape starts collapsed and expands`() {
        setContent(state(isScientificPanelVisible = true))

        val toggle = composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE_TOGGLE)
        toggle.assertIsDisplayed().assertHeightIsAtLeast(48.dp).assertContentDescriptionEquals("Show session tape")
        entry(30L).assertDoesNotExist()

        toggle.performClick()

        entry(30L).assertIsDisplayed()
        toggle.assertContentDescriptionEquals("Hide session tape")
    }

    @Test
    @Config(qualifiers = "w360dp-h560dp")
    fun `given short portrait with the panel closed when shown then the tape is expanded`() {
        setContent(state(isScientificPanelVisible = false))

        composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE_TOGGLE).assertDoesNotExist()
        entry(30L).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h560dp")
    fun `given portuguese and collapsed tape when shown then the count uses the plural and the decimal comma`() {
        setContent(state(isScientificPanelVisible = true))

        composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE_TOGGLE, useUnmergedTree = true)
            .assertContentDescriptionEquals("Mostrar fita da sessão")
        composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE_TOGGLE).performClick()
        entry(30L).assertTextEquals("1,5×2 = 3")
    }

    private fun assertEverythingFits() {
        listOf(
            SemanticsTags.DISPLAY_EXPRESSION,
            SemanticsTags.KEY_EQUALS,
            SemanticsTags.KEY_CLEAR,
            SemanticsTags.TOOLBAR_UNDO,
            SemanticsTags.TOOLBAR_REDO,
            SemanticsTags.KEY_BACKSPACE,
        ).forEach { tag -> composeRule.onNodeWithTag(tag).assertIsDisplayed() }
        entry(30L).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `given landscape with a full tape when shown then tape display toolbar and keys fit`() {
        setContent(state(tape = (1L..30L).map { TapeEntryUi(it, "$it×2", BigDecimal(it * 2)) }, canUndo = true))

        assertEverythingFits()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp", fontScale = 2.0f)
    fun `given 200 percent font with a full tape when shown then tape display toolbar and keys fit`() {
        setContent(state(tape = (1L..30L).map { TapeEntryUi(it, "$it×2", BigDecimal(it * 2)) }, canUndo = true))

        assertEverythingFits()
    }
}
