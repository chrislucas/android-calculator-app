package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.repository.FakeCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent.HistoryEditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.TapeEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.TapeEntryUi
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Fita da sessão e desfazer/refazer no ViewModel (spec 06, R1.6, R2.2, R3). */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
class CalculatorViewModelSessionTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val operations = FakeOperationRepository()
    private val sessionLog = InMemorySessionOperationLog()

    private fun TestScope.createViewModel() = CalculatorViewModel(
        savedStateHandle = SavedStateHandle(),
        engine = ExpressionEngine(),
        editor = ExpressionEditor(),
        preferencesRepository = FakeCalculatorPreferencesRepository(),
        operationRepository = operations,
        sessionLog = sessionLog,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    ).also { advanceUntilIdle() }

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private val CalculatorViewModel.ready: CalculatorUiState.Ready get() = uiState.value as CalculatorUiState.Ready

    private fun CalculatorViewModel.type(keys: String) {
        keys.forEach { key ->
            onEvent(
                when (key) {
                    in '0'..'9' -> InputEvent.DigitPressed(key.digitToInt())
                    '+' -> InputEvent.OperatorPressed(BinaryOperator.ADD)
                    '×' -> InputEvent.OperatorPressed(BinaryOperator.MULTIPLY)
                    else -> error("Tecla sem evento: $key")
                },
            )
        }
    }

    private fun operation(timestamp: Long, expression: String, result: String) =
        Operation("id-$timestamp", null, timestamp, expression, "", BigDecimal(result), AngleMode.DEG)

    @Test
    fun `given new view model when created then there is nothing to undo or redo`() = runViewModelTest {
        val viewModel = createViewModel()

        assertFalse(viewModel.ready.canUndo)
        assertFalse(viewModel.ready.canRedo)
    }

    @Test
    fun `given typed keys when undone and redone then expressions come back one step at a time`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("12+")

        viewModel.onEvent(HistoryEditEvent.UndoPressed)
        advanceUntilIdle()
        val afterUndo = viewModel.ready
        viewModel.onEvent(HistoryEditEvent.RedoPressed)
        advanceUntilIdle()

        assertEquals("12", afterUndo.expression)
        assertTrue(afterUndo.canUndo && afterUndo.canRedo)
        assertEquals("12+", viewModel.ready.expression)
        assertFalse(viewModel.ready.canRedo)
    }

    @Test
    fun `given undone step when a new key is pressed then redo is no longer available`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("12")
        viewModel.onEvent(HistoryEditEvent.UndoPressed)

        viewModel.type("5")
        advanceUntilIdle()

        assertEquals("15", viewModel.ready.expression)
        assertFalse(viewModel.ready.canRedo)
    }

    @Test
    fun `given result shown when undone then the expression before equals returns and the operation stays recorded`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2+3")
        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()
        assertTrue(viewModel.ready.isResultShown)

        viewModel.onEvent(HistoryEditEvent.UndoPressed)
        advanceUntilIdle()

        assertEquals("2+3", viewModel.ready.expression)
        assertFalse(viewModel.ready.isResultShown)
        assertEquals(1, operations.recorded.size)
    }

    @Test
    fun `given clear and backspace when undone then each one is a step`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("123")
        viewModel.onEvent(EditEvent.BackspacePressed)
        viewModel.onEvent(EditEvent.ClearPressed)

        viewModel.onEvent(HistoryEditEvent.UndoPressed)
        advanceUntilIdle()
        val afterFirstUndo = viewModel.ready.expression
        viewModel.onEvent(HistoryEditEvent.UndoPressed)
        advanceUntilIdle()

        assertEquals("12", afterFirstUndo)
        assertEquals("123", viewModel.ready.expression)
    }

    @Test
    fun `given ignored key when pressed then no undo step is created`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("+")
        advanceUntilIdle()

        assertEquals("", viewModel.ready.expression)
        assertFalse(viewModel.ready.canUndo)
    }

    @Test
    fun `given empty stacks when undo and redo are pressed then nothing changes`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("7")

        viewModel.onEvent(HistoryEditEvent.RedoPressed)
        viewModel.onEvent(HistoryEditEvent.UndoPressed)
        viewModel.onEvent(HistoryEditEvent.UndoPressed)
        advanceUntilIdle()

        assertEquals("", viewModel.ready.expression)
        assertFalse(viewModel.ready.canUndo)
        assertTrue(viewModel.ready.canRedo)
    }

    @Test
    fun `given operations in the session log when observed then the tape shows them in timestamp order`() = runViewModelTest {
        val viewModel = createViewModel()

        sessionLog.put(operation(20L, "5×4", "20"))
        sessionLog.put(operation(10L, "2+3", "5"))
        advanceUntilIdle()

        assertEquals(
            listOf(TapeEntryUi(10L, "2+3", BigDecimal("5")), TapeEntryUi(20L, "5×4", BigDecimal("20"))),
            viewModel.ready.tape,
        )
    }

    @Test
    fun `given tape entry when clicked then its full result is inserted and can be undone`() = runViewModelTest {
        sessionLog.put(operation(10L, "1÷3", "0.3333333333333333333333333333333333"))
        val viewModel = createViewModel()
        viewModel.type("2+")

        viewModel.onEvent(TapeEvent.EntryClicked(10L))
        advanceUntilIdle()
        val inserted = viewModel.ready.expression
        viewModel.onEvent(HistoryEditEvent.UndoPressed)
        advanceUntilIdle()

        assertEquals("2+0.3333333333333333333333333333333333", inserted)
        assertEquals("2+", viewModel.ready.expression)
    }

    @Test
    fun `given result shown when a tape entry is clicked then a new expression starts with its result`() = runViewModelTest {
        sessionLog.put(operation(10L, "6×7", "42"))
        val viewModel = createViewModel()
        viewModel.type("2+3")
        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        viewModel.onEvent(TapeEvent.EntryClicked(10L))
        advanceUntilIdle()

        assertEquals("42", viewModel.ready.expression)
        assertFalse(viewModel.ready.isResultShown)
    }

    @Test
    fun `given unknown timestamp when a tape entry is clicked then nothing changes`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("9")

        viewModel.onEvent(TapeEvent.EntryClicked(999L))
        advanceUntilIdle()

        assertEquals("9", viewModel.ready.expression)
    }
}
