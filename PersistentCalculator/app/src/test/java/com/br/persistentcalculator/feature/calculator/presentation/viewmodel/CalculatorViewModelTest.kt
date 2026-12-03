package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.presentation.effect.CalculatorUiEffect
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle e UnconfinedTestDispatcher
class CalculatorViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) = CalculatorViewModel(
        savedStateHandle = savedStateHandle,
        engine = ExpressionEngine(),
        editor = ExpressionEditor(),
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    )

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private val CalculatorViewModel.ready: CalculatorUiState.Ready get() = uiState.value as CalculatorUiState.Ready

    /** Digita a expressão tecla a tecla (dígitos, `.`, `+ − × ÷`, `( )`, `%`). */
    private fun CalculatorViewModel.type(keys: String) {
        keys.forEach { key -> onEvent(eventFor(key)) }
    }

    private fun eventFor(key: Char): CalculatorUiEvent = when (key) {
        in '0'..'9' -> InputEvent.DigitPressed(key.digitToInt())
        '.' -> InputEvent.DecimalPointPressed
        '+' -> InputEvent.OperatorPressed(BinaryOperator.ADD)
        '−' -> InputEvent.OperatorPressed(BinaryOperator.SUBTRACT)
        '×' -> InputEvent.OperatorPressed(BinaryOperator.MULTIPLY)
        '÷' -> InputEvent.OperatorPressed(BinaryOperator.DIVIDE)
        '(', ')' -> InputEvent.ParenthesisPressed
        '%' -> InputEvent.PercentPressed
        else -> error("Tecla sem evento: $key")
    }

    @Test
    fun `given new view model when created then display is empty`() = runViewModelTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(CalculatorUiState.Ready(expression = "", preview = ResultPreview.None, isResultShown = false), viewModel.uiState.value)
    }

    @Test
    fun `given valid expression when typed then live preview shows the result`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("2(3+4)")
        advanceUntilIdle()

        assertEquals("2(3+4)", viewModel.ready.expression)
        assertEquals(ResultPreview.Value(BigDecimal(14)), viewModel.ready.preview)
        assertFalse(viewModel.ready.isResultShown)
    }

    @Test
    fun `given incomplete expression when typed then live preview is empty`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("2+")
        advanceUntilIdle()

        assertEquals(ResultPreview.None, viewModel.ready.preview)
    }

    @Test
    fun `given single number when typed then live preview is empty`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("42")
        advanceUntilIdle()

        assertEquals(ResultPreview.None, viewModel.ready.preview)
    }

    @Test
    fun `given division by zero when typed then live preview shows a non final error`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("1÷0")
        advanceUntilIdle()

        assertEquals(ResultPreview.Error(MathError.DivisionByZero, isFinal = false), viewModel.ready.preview)
    }

    @Test
    fun `given valid expression when equals is pressed then result is shown`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2(3+4)")

        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        assertTrue(viewModel.ready.isResultShown)
        assertEquals("2(3+4)", viewModel.ready.expression)
        assertEquals(ResultPreview.Value(BigDecimal(14)), viewModel.ready.preview)
    }

    @Test
    fun `given result shown when operator is pressed then expression continues from the result`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2(3+4)")
        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        viewModel.type("+")
        advanceUntilIdle()

        assertEquals("14+", viewModel.ready.expression)
        assertFalse(viewModel.ready.isResultShown)
    }

    @Test
    fun `given long result shown when operator is pressed then the full value is used`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("1÷3")
        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        viewModel.type("×3")
        advanceUntilIdle()

        assertEquals("0.3333333333333333333333333333333333×3", viewModel.ready.expression)
        assertEquals(ResultPreview.Value(BigDecimal("0.9999999999999999999999999999999999")), viewModel.ready.preview)
    }

    @Test
    fun `given result shown when digit is pressed then a new expression starts`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2(3+4)")
        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        viewModel.type("5")
        advanceUntilIdle()

        assertEquals(CalculatorUiState.Ready(expression = "5", preview = ResultPreview.None, isResultShown = false), viewModel.ready)
    }

    @Test
    fun `given incomplete expression when equals is pressed then final error is shown and expression is kept`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2+")

        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        assertEquals("2+", viewModel.ready.expression)
        assertEquals(
            ResultPreview.Error(SyntaxError.MissingOperand(position = 2, isIncomplete = true), isFinal = true),
            viewModel.ready.preview,
        )
        assertFalse(viewModel.ready.isResultShown)
    }

    @Test
    fun `given math error when equals is pressed then final error is shown`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("1÷0")

        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        assertEquals(ResultPreview.Error(MathError.DivisionByZero, isFinal = true), viewModel.ready.preview)
    }

    @Test
    fun `given final error when expression is edited then the error disappears`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2+")
        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        viewModel.type("3")
        advanceUntilIdle()

        assertEquals(ResultPreview.Value(BigDecimal(5)), viewModel.ready.preview)
    }

    @Test
    fun `given empty expression when equals is pressed then nothing changes`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        assertEquals(CalculatorUiState.Ready(expression = "", preview = ResultPreview.None, isResultShown = false), viewModel.ready)
    }

    @Test
    fun `given expression when backspace and clear are pressed then expression is edited`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("12+3")

        viewModel.onEvent(EditEvent.BackspacePressed)
        advanceUntilIdle()
        val afterBackspace = viewModel.ready.expression
        viewModel.onEvent(EditEvent.ClearPressed)
        advanceUntilIdle()

        assertEquals("12+", afterBackspace)
        assertEquals("", viewModel.ready.expression)
    }

    @Test
    fun `given sign and percent keys when pressed then the editor rules apply`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("50")

        viewModel.onEvent(InputEvent.ToggleSignPressed)
        viewModel.type("+.5%")
        advanceUntilIdle()

        assertEquals("(−50)+0.5%", viewModel.ready.expression)
        assertEquals(ResultPreview.Value(BigDecimal("-50.25")), viewModel.ready.preview)
    }

    @Test
    fun `given edited expression when state is saved then a new view model restores it`() = runViewModelTest {
        val savedStateHandle = SavedStateHandle()
        createViewModel(savedStateHandle).type("7×6")
        advanceUntilIdle()

        val restored = createViewModel(savedStateHandle)
        advanceUntilIdle()

        assertEquals(
            CalculatorUiState.Ready(expression = "7×6", preview = ResultPreview.Value(BigDecimal(42)), isResultShown = false),
            restored.ready,
        )
    }

    @Test
    fun `given result shown when state is saved then a new view model restores the result and continues from it`() = runViewModelTest {
        val savedStateHandle = SavedStateHandle()
        val original = createViewModel(savedStateHandle)
        original.type("1÷3")
        original.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        val restored = createViewModel(savedStateHandle)
        advanceUntilIdle()
        val restoredState = restored.ready
        restored.type("+")
        advanceUntilIdle()

        assertTrue(restoredState.isResultShown)
        assertEquals(ResultPreview.Value(BigDecimal("0.3333333333333333333333333333333333")), restoredState.preview)
        assertEquals("0.3333333333333333333333333333333333+", restored.ready.expression)
    }

    @Test
    fun `given navigation clicks when handled then navigation effects are sent once`() = runViewModelTest {
        val viewModel = createViewModel()
        val effects = mutableListOf<CalculatorUiEffect>()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiEffect.toList(effects) }

        viewModel.onEvent(NavigationEvent.HistoryClicked)
        viewModel.onEvent(NavigationEvent.GraphClicked)
        advanceUntilIdle()
        collector.cancel()

        assertEquals(listOf(CalculatorUiEffect.NavigateToHistory, CalculatorUiEffect.NavigateToGraph), effects)
    }
}
