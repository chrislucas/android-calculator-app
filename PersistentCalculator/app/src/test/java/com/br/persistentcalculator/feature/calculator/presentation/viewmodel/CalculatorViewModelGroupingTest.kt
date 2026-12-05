package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.repository.FakeCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Spec 09: fechamentos fantasmas, `=` completando e realce do par. */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle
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

    /** Digita tecla a tecla: dígitos, `+ − ×`, `( )` inteligente. */
    private fun CalculatorViewModel.type(keys: String) {
        keys.forEach { key -> onEvent(eventFor(key)) }
    }

    private fun eventFor(key: Char): CalculatorUiEvent = when (key) {
        in '0'..'9' -> InputEvent.DigitPressed(key.digitToInt())
        '+' -> InputEvent.OperatorPressed(BinaryOperator.ADD)
        '−' -> InputEvent.OperatorPressed(BinaryOperator.SUBTRACT)
        '×' -> InputEvent.OperatorPressed(BinaryOperator.MULTIPLY)
        '(', ')' -> InputEvent.ParenthesisPressed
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
}
