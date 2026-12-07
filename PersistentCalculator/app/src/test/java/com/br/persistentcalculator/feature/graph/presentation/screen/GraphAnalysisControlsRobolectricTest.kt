package com.br.persistentcalculator.feature.graph.presentation.screen

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.ValueTableRow
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.AnalysisEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TableEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import com.br.persistentcalculator.feature.graph.presentation.state.TableInputError
import com.br.persistentcalculator.feature.graph.presentation.state.ValueTableUi
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** **Analisar**, menu do gráfico, **Limpar gráficos** e tabela de valores (spec 12, R1.1, R2 e R3.4), sem ViewModel. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class GraphAnalysisControlsRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val viewport = Viewport(-10.0, 10.0, -6.0, 6.0)
    private val events = mutableListOf<GraphUiEvent>()

    private fun state(isAnalysisEnabled: Boolean = false, table: ValueTableUi? = null, isClearConfirmationVisible: Boolean = false) =
        GraphUiState.Ready(
            functions = listOf(FunctionInputUi("a", "x^2", 0, isVisible = true, error = null, revision = 1)),
            viewport = viewport,
            plots = emptyList(),
            axis = AxisUi(AxisTicks.compute(viewport.xMin, viewport.xMax), AxisTicks.compute(viewport.yMin, viewport.yMax)),
            trace = null,
            angleMode = AngleMode.RAD,
            isAnalysisEnabled = isAnalysisEnabled,
            table = table,
            isClearConfirmationVisible = isClearConfirmationVisible,
        )

    private fun setContent(state: GraphUiState) {
        composeRule.setContent {
            PersistentCalculatorTheme { GraphContent(uiState = state, onEvent = { events += it }, onNavigateBack = {}) }
        }
    }

    private fun sentEvents() = events.filterNot { it is ViewportEvent.CanvasSized }

    private fun table(
        rows: List<ValueTableRow> = listOf(ValueTableRow(BigDecimal("0.3"), listOf(0.09, Double.NaN))),
        error: TableInputError? = null,
        isTruncated: Boolean = false,
    ) = ValueTableUi("-1", "0.1", error, colorIndexes = listOf(0, 1), rows = rows, isTruncated = isTruncated)

    @Test
    fun `given analyze off when clicked then it toggles and reads as not selected with a 48 dp target`() {
        setContent(state(isAnalysisEnabled = false))

        val chip = composeRule.onNodeWithTag(SemanticsTags.GRAPH_ANALYZE).assertIsNotSelected()
        // O chip desenha 36 dp; o alvo de toque é expandido para 48 dp.
        val touchHeightDp = chip.fetchSemanticsNode().touchBoundsInRoot.height / composeRule.density.density
        assertTrue("alvo de toque com $touchHeightDp dp", touchHeightDp >= 48f)
        chip.performClick()

        assertEquals(listOf<GraphUiEvent>(AnalysisEvent.Toggled), sentEvents())
    }

    @Test
    fun `given analyze on when shown then it is selected`() {
        setContent(state(isAnalysisEnabled = true))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_ANALYZE).assertIsSelected()
    }

    @Test
    fun `given the menu when its items are clicked then the table opens and clear asks for confirmation`() {
        setContent(state())
        val menu = composeRule.onNodeWithTag(SemanticsTags.GRAPH_MENU)

        menu.assertContentDescriptionEquals("More graph options").performClick()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_MENU_TABLE).performClick()
        menu.performClick()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_MENU_CLEAR).performClick()

        assertEquals(listOf(TableEvent.Opened, FunctionEvent.ClearAllClicked), sentEvents())
    }

    @Test
    fun `given the clear confirmation when confirmed or canceled then each sends its event`() {
        setContent(state(isClearConfirmationVisible = true))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CLEAR_DIALOG).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CLEAR_CANCEL).performClick()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CLEAR_CONFIRM).performClick()

        assertEquals(listOf(FunctionEvent.ClearAllDismissed, FunctionEvent.ClearAllConfirmed), sentEvents())
    }

    @Test
    fun `given the table when shown then x is exact and each row is read with every function`() {
        setContent(state(table = table()))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_TABLE_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_TABLE_ROW_PREFIX + 0)
            .assertContentDescriptionEquals("x equals 0.3: function 1 equals 0.09, function 2 equals undefined")
    }

    @Test
    fun `given the table fields when edited then start and step are sent as typed`() {
        setContent(state(table = table()))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_TABLE_START).performTextReplacement("−2")
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_TABLE_STEP).performTextReplacement("0,5")

        // O estado do teste é fixo: o campo de início pode reenviar o valor antigo ao perder o foco.
        assertEquals(TableEvent.StartChanged("−2"), sentEvents().first())
        assertEquals(TableEvent.StepChanged("0,5"), sentEvents().last())
    }

    @Test
    fun `given an invalid step when shown then the message explains it and the table is empty`() {
        setContent(state(table = table(rows = emptyList(), error = TableInputError.INVALID_STEP)))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_TABLE_ERROR).assertTextEquals("Step must be a number greater than 0")
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_TABLE_ROW_PREFIX + 0).assertDoesNotExist()
    }

    @Test
    fun `given a truncated table when shown then it says only the first rows are listed`() {
        val rows = (0 until 200).map { ValueTableRow(BigDecimal(it), listOf(it.toDouble(), it.toDouble())) }
        setContent(state(table = table(rows = rows, isTruncated = true)))

        composeRule.onNodeWithTag(SemanticsTags.GRAPH_TABLE_TRUNCATED).assertTextEquals("Showing the first 200 rows")
    }

    private fun assertBarAndTableAreShown() {
        listOf(SemanticsTags.GRAPH_ANALYZE, SemanticsTags.GRAPH_ANGLE_MODE, SemanticsTags.GRAPH_MENU).forEach {
            composeRule.onNodeWithTag(it).assertIsDisplayed()
        }
        listOf(SemanticsTags.GRAPH_TABLE_START, SemanticsTags.GRAPH_TABLE_STEP, SemanticsTags.GRAPH_TABLE_ROW_PREFIX + 0).forEach {
            composeRule.onNodeWithTag(it).assertIsDisplayed()
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp", fontScale = 2.0f)
    fun `given font at 200 percent on a narrow phone when the table is open then the bar and the table fit`() {
        setContent(state(isAnalysisEnabled = true, table = table()))

        assertBarAndTableAreShown()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `given landscape when the table is open then the bar and the table fit`() {
        setContent(state(isAnalysisEnabled = true, table = table()))

        assertBarAndTableAreShown()
    }
}
