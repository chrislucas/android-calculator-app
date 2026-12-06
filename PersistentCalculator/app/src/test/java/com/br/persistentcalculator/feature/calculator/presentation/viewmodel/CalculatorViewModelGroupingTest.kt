package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.repository.FakeCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Spec 09: fechamentos fantasmas, `=` completando e realce do par. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle, advanceTimeBy e runCurrent
class CalculatorViewModelGroupingTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val operationRepository = FakeOperationRepository()

    private fun TestScope.createViewModel() = CalculatorViewModel(
        savedStateHandle = SavedStateHandle(),
        engine = ExpressionEngine(),
        editor = ExpressionEditor(),
        preferencesRepository = FakeCalculatorPreferencesRepository(),
        operationRepository = operationRepository,
        sessionLog = InMemorySessionOperationLog(),
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    ).also { advanceUntilIdle() }

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private val CalculatorViewModel.ready: CalculatorUiState.Ready get() = uiState.value as CalculatorUiState.Ready

    /** Digita tecla a tecla: dígitos, `+ − ×`, `( )` inteligente, `[` e `{` (menu do toque longo). */
    private fun CalculatorViewModel.type(keys: String) {
        keys.forEach { key -> onEvent(eventFor(key)) }
    }

    private fun eventFor(key: Char): CalculatorUiEvent = when (key) {
        in '0'..'9' -> InputEvent.DigitPressed(key.digitToInt())
        '+' -> InputEvent.OperatorPressed(BinaryOperator.ADD)
        '−' -> InputEvent.OperatorPressed(BinaryOperator.SUBTRACT)
        '×' -> InputEvent.OperatorPressed(BinaryOperator.MULTIPLY)
        '(', ')' -> InputEvent.ParenthesisPressed
        '[' -> InputEvent.OpenGroupPressed(GroupingKind.BRACKET)
        '{' -> InputEvent.OpenGroupPressed(GroupingKind.BRACE)
        else -> error("Tecla sem evento: $key")
    }

    @Test
    fun `given unclosed parenthesis when typed then live preview evaluates with the missing closing`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("2×(3+4")
        advanceUntilIdle()

        assertEquals("2×(3+4", viewModel.ready.expression)
        assertEquals(ResultPreview.Value(BigDecimal(14)), viewModel.ready.preview)
    }

    @Test
    fun `given unclosed group ending in an operator when typed then live preview stays empty`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("2×(3+")
        advanceUntilIdle()

        assertEquals(ResultPreview.None, viewModel.ready.preview)
    }

    @Test
    fun `given open groupings when typed then the missing closings are ghosts in the state`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("2×(3+[4−1")
        advanceUntilIdle()

        assertEquals("2×(3+[4−1", viewModel.ready.expression)
        assertEquals("])", viewModel.ready.ghostClosings)
        assertEquals(ResultPreview.Value(BigDecimal(12)), viewModel.ready.preview)
    }

    @Test
    fun `given balanced expression when typed then there are no ghosts`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("{2+3)")
        advanceUntilIdle()

        assertEquals("{2+3}", viewModel.ready.expression)
        assertEquals("", viewModel.ready.ghostClosings)
    }

    @Test
    fun `given ghosts when backspace is pressed then it erases typed text and ghosts go only with their opening`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2×[3")

        viewModel.onEvent(EditEvent.BackspacePressed)
        advanceUntilIdle()

        assertEquals("2×[", viewModel.ready.expression)
        assertEquals("]", viewModel.ready.ghostClosings)

        viewModel.onEvent(EditEvent.BackspacePressed)
        advanceUntilIdle()

        assertEquals("2×", viewModel.ready.expression)
        assertEquals("", viewModel.ready.ghostClosings)
    }

    @Test
    fun `given ghosts when equals is pressed then they join the expression that is shown and recorded`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2×(3+[4−1")

        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        assertEquals("2×(3+[4−1])", viewModel.ready.expression)
        assertEquals("", viewModel.ready.ghostClosings)
        assertTrue(viewModel.ready.isResultShown)
        assertEquals(ResultPreview.Value(BigDecimal(12)), viewModel.ready.preview)
        assertEquals(listOf("2×(3+[4−1])"), operationRepository.recorded.map { it.expression })
    }

    @Test
    fun `given ghosts that do not complete the expression when equals is pressed then nothing is recorded and ghosts stay ghosts`() =
        runViewModelTest {
            val viewModel = createViewModel()
            viewModel.type("2×(3+")

            viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
            advanceUntilIdle()

            assertEquals("2×(3+", viewModel.ready.expression)
            assertEquals(")", viewModel.ready.ghostClosings)
            assertEquals(
                ResultPreview.Error(SyntaxError.MissingOperand(position = 5, isIncomplete = false), isFinal = true),
                viewModel.ready.preview,
            )
            assertEquals(emptyList<String>(), operationRepository.recorded.map { it.expression })
        }

    @Test
    fun `given typed closing when shown then its pair is highlighted for 600 ms`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2×[3+1")

        viewModel.type(")")
        runCurrent()
        val highlighted = viewModel.ready.highlightedGroupingRange
        advanceTimeBy(599)
        runCurrent()
        val before = viewModel.ready.highlightedGroupingRange
        advanceTimeBy(2)
        runCurrent()

        assertEquals("2×[3+1]", viewModel.ready.expression)
        assertEquals(2..6, highlighted)
        assertEquals(2..6, before)
        assertNull(viewModel.ready.highlightedGroupingRange)
    }

    @Test
    fun `given second closing typed during a highlight when shown then the new pair takes over with a fresh 600 ms`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("(2×[3+1")
        viewModel.type(")")
        runCurrent()
        advanceTimeBy(400)

        viewModel.type(")")
        runCurrent()
        advanceTimeBy(400)
        runCurrent()

        assertEquals(0..8, viewModel.ready.highlightedGroupingRange)
    }

    @Test
    fun `given highlighted closing when it is erased then the highlight is gone at once`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("(2+3)")
        runCurrent()

        viewModel.onEvent(EditEvent.BackspacePressed)
        runCurrent()

        assertEquals("(2+3", viewModel.ready.expression)
        assertNull(viewModel.ready.highlightedGroupingRange)
    }

    @Test
    fun `given keys that do not close a grouping when typed then nothing is highlighted`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("[2+3")
        runCurrent()

        assertNull(viewModel.ready.highlightedGroupingRange)
    }
}
