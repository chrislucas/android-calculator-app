package com.br.persistentcalculator.feature.history.presentation.screen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.DeleteEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.history.presentation.state.DayLabel
import com.br.persistentcalculator.feature.history.presentation.state.HistorySectionUi
import com.br.persistentcalculator.feature.history.presentation.state.HistoryUiState
import com.br.persistentcalculator.feature.history.presentation.state.OperationDetailUi
import com.br.persistentcalculator.feature.history.presentation.state.OperationItemUi
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tela de histórico sem ViewModel (spec 07): seções, itens, estado vazio, diálogo, detalhe e eventos. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class HistoryContentRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val continuation = OperationItemUi("op-2", "3.5×1000000", BigDecimal("3500000"), LocalTime.of(9, 42), isContinuation = true)
    private val root = OperationItemUi("op-1", "1.5+2", BigDecimal("3.5"), LocalTime.of(9, 41), isContinuation = false, childCount = 2)
    private val older = OperationItemUi("op-0", "1÷3", BigDecimal("0.3333333333333333333333333333333333"), LocalTime.of(18, 5), false)
    private val sections = listOf(
        HistorySectionUi(DayLabel.Today, listOf(continuation, root)),
        HistorySectionUi(DayLabel.Yesterday, listOf(older.copy(id = "op-y"))),
        HistorySectionUi(DayLabel.Date(LocalDate.of(2026, 12, 1)), listOf(older)),
    )
    private val detail = OperationDetailUi(
        id = "op-0",
        expression = "1÷3",
        result = BigDecimal("0.3333333333333333333333333333333333"),
        postfixNotation = "1 3 ÷",
        angleMode = AngleMode.RAD,
        dateTime = LocalDateTime.of(2026, 12, 1, 18, 5, 12),
    )

    private val events = mutableListOf<HistoryUiEvent>()

    private fun setContent(state: HistoryUiState) {
        composeRule.setContent { PersistentCalculatorTheme { HistoryContent(uiState = state, onEvent = { events += it }) } }
    }

    private fun item(id: String) = composeRule.onNodeWithTag(SemanticsTags.HISTORY_ITEM_PREFIX + id)

    private fun headers(): List<String> = composeRule.onAllNodesWithTag(SemanticsTags.HISTORY_SECTION_HEADER).fetchSemanticsNodes()
        .map { node -> node.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString { it.text } }

    @Test
    fun `given sections when shown then headers read today yesterday and the long date`() {
        setContent(HistoryUiState.Content(sections))

        assertEquals(listOf("Today", "Yesterday", "December 1, 2026"), headers())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given portuguese when shown then headers and numbers use the locale`() {
        setContent(HistoryUiState.Content(sections))

        assertEquals(listOf("Hoje", "Ontem", "1 de dezembro de 2026"), headers())
        composeRule.onNodeWithText("3,5×1000000").assertIsDisplayed()
        composeRule.onNodeWithText("= 3.500.000").assertIsDisplayed()
    }

    @Test
    fun `given items when shown then expression result and time are displayed and only continuations have the marker`() {
        setContent(HistoryUiState.Content(sections))
        val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.US)

        item("op-2").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("3.5×1000000").assertIsDisplayed()
        composeRule.onNodeWithText("= 3,500,000").assertIsDisplayed()
        composeRule.onNodeWithText(time.format(LocalTime.of(9, 42))).assertIsDisplayed()
        composeRule.onAllNodesWithTag(SemanticsTags.HISTORY_ITEM_CONTINUATION, useUnmergedTree = true).fetchSemanticsNodes()
            .also { assertEquals(1, it.size) }
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_ITEM_CONTINUATION, useUnmergedTree = true)
            .assertContentDescriptionEquals("Continues a previous calculation")
    }

    @Test
    fun `given item when clicked swiped or deleted by accessibility action then the events are sent`() {
        setContent(HistoryUiState.Content(sections))

        item("op-1").performClick()
        item("op-1").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        val deleteAction = item("op-2").fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == "Delete" }
        val handled = deleteAction.action()

        assertEquals(
            listOf(HistoryUiEvent.ItemClicked("op-1"), DeleteEvent.DeleteRequested("op-1"), DeleteEvent.DeleteRequested("op-2")),
            events,
        )
        assertEquals(true, handled)
    }

    @Test
    fun `given empty history when shown then the empty state is displayed without the clear menu`() {
        setContent(HistoryUiState.Empty)

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_EMPTY).assertIsDisplayed()
        composeRule.onNodeWithText("No calculations yet").assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_MENU).assertDoesNotExist()
    }

    @Test
    fun `given back and menu buttons when shown then they have spoken labels and 48 dp targets`() {
        setContent(HistoryUiState.Content(sections))

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_BACK).assertContentDescriptionEquals("Back")
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_MENU).assertContentDescriptionEquals("More options")
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)

        assertEquals(listOf<HistoryUiEvent>(HistoryUiEvent.BackPressed), events)
    }

    @Test
    fun `given clear history in the menu when confirmed then clear all is sent once`() {
        setContent(HistoryUiState.Content(sections))

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_MENU).performClick()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_CLEAR).performClick()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_CLEAR_DIALOG).assertIsDisplayed()
        composeRule.onNodeWithText("Clear history?").assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_CLEAR_CONFIRM).performClick()

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_CLEAR_DIALOG).assertDoesNotExist()
        assertEquals(listOf<HistoryUiEvent>(DeleteEvent.ClearAllConfirmed), events)
    }

    @Test
    fun `given clear dialog when cancelled then nothing is sent`() {
        setContent(HistoryUiState.Content(sections))

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_MENU).performClick()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_CLEAR).performClick()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_CLEAR_CANCEL).performClick()

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_CLEAR_DIALOG).assertDoesNotExist()
        assertEquals(emptyList<HistoryUiEvent>(), events)
    }

    @Test
    fun `given selected detail when shown then the sheet has full result rpn angle mode and date`() {
        setContent(HistoryUiState.Content(sections, detail))
        val dateTime = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG, FormatStyle.MEDIUM).withLocale(Locale.US)

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(
                hasTestTag(SemanticsTags.HISTORY_DETAIL_RESULT),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().isNotEmpty()
        }
        fun field(tag: String) = composeRule.onNodeWithTag(tag, useUnmergedTree = true)
        field(SemanticsTags.HISTORY_DETAIL_EXPRESSION).assertTextEquals("1÷3")
        field(SemanticsTags.HISTORY_DETAIL_RESULT).assertTextEquals("0.3333333333333333333333333333333333")
        field(SemanticsTags.HISTORY_DETAIL_RPN).assertTextEquals("1 3 ÷")
        field(SemanticsTags.HISTORY_DETAIL_ANGLE_MODE).assertTextEquals("Radians")
        field(SemanticsTags.HISTORY_DETAIL_DATE).assertTextEquals(dateTime.format(detail.dateTime))
    }

    @Test
    fun `given open detail when copy and delete are clicked then the events carry its id`() {
        setContent(HistoryUiState.Content(sections, detail))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag(SemanticsTags.HISTORY_DETAIL_COPY)).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_DETAIL_COPY).assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_DETAIL_DELETE).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf(HistoryUiEvent.CopyResultClicked("op-0"), DeleteEvent.DeleteRequested("op-0")), events)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land", fontScale = 2.0f)
    fun `given landscape with 200 percent font when shown then the bar and the first item fit`() {
        setContent(HistoryUiState.Content(sections))

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_BACK).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_MENU).assertIsDisplayed()
        item("op-2").assertIsDisplayed()
    }

    @Test
    fun `given item with children when shown then only it shows the count`() {
        setContent(HistoryUiState.Content(sections))

        val counts = composeRule.onAllNodesWithTag(SemanticsTags.HISTORY_ITEM_CHILD_COUNT, useUnmergedTree = true).fetchSemanticsNodes()
        composeRule.onNodeWithText("2 continuations", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(1, counts.size)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given portuguese when an item has one child then the count is singular`() {
        setContent(HistoryUiState.Content(listOf(HistorySectionUi(DayLabel.Today, listOf(root.copy(childCount = 1))))))

        composeRule.onNodeWithText("1 continuação", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `given open detail when continue edit and view chain are clicked then the navigation events carry its id`() {
        setContent(HistoryUiState.Content(sections, detail))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag(SemanticsTags.HISTORY_DETAIL_LINEAGE)).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(SemanticsTags.HISTORY_DETAIL_CONTINUE).assertTextContains("Continue from result")
            .assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_DETAIL_EDIT).assertTextContains("Edit expression")
            .assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag(SemanticsTags.HISTORY_DETAIL_LINEAGE).assertTextContains("View chain")
            .assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(
            listOf(
                NavigationEvent.ContinueClicked("op-0", ContinueMode.FROM_RESULT),
                NavigationEvent.ContinueClicked("op-0", ContinueMode.EDIT_EXPRESSION),
                NavigationEvent.ViewLineageClicked("op-0"),
            ),
            events,
        )
    }
}
