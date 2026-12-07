package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.model.CalculatorPreferences
import com.br.persistentcalculator.feature.calculator.domain.repository.FakeCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.effect.CalculatorUiEffect
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Gravação das operações no `=` e encadeamento (spec 05, R4). */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle e UnconfinedTestDispatcher
class CalculatorViewModelOperationTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val operations = FakeOperationRepository()

    private fun TestScope.createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        preferences: CalculatorPreferences = CalculatorPreferences(),
    ) = CalculatorViewModel(
        savedStateHandle = savedStateHandle,
        engine = ExpressionEngine(),
        editor = ExpressionEditor(),
        preferencesRepository = FakeCalculatorPreferencesRepository(preferences),
        operationRepository = operations,
        sessionLog = InMemorySessionOperationLog(),
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    ).also { advanceUntilIdle() }

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private val CalculatorViewModel.ready: CalculatorUiState.Ready get() = uiState.value as CalculatorUiState.Ready

    /** Digita tecla a tecla (dígitos, `+ − × ÷`, `( )`) e, com `=` no fim, aperta igual. */
    private fun CalculatorViewModel.type(keys: String) {
        keys.forEach { key ->
            val event = when (key) {
                in '0'..'9' -> InputEvent.DigitPressed(key.digitToInt())
                '+' -> InputEvent.OperatorPressed(BinaryOperator.ADD)
                '−' -> InputEvent.OperatorPressed(BinaryOperator.SUBTRACT)
                '×' -> InputEvent.OperatorPressed(BinaryOperator.MULTIPLY)
                '÷' -> InputEvent.OperatorPressed(BinaryOperator.DIVIDE)
                '(', ')' -> InputEvent.ParenthesisPressed
                '=' -> CalculatorUiEvent.EqualsPressed
                else -> error("Tecla sem evento: $key")
            }
            onEvent(event)
        }
    }

    @Test
    fun `given valid expression when equals is pressed then one operation is recorded with the engine RPN`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("2(3+4)=")
        advanceUntilIdle()

        val expected = Operation("id-1", null, 0L, "2(3+4)", "2 3 4 + ×", BigDecimal(14), AngleMode.DEG)
        assertEquals(listOf(expected), operations.recorded)
        assertTrue(viewModel.ready.isResultShown)
        assertEquals(ResultPreview.Value(BigDecimal(14)), viewModel.ready.preview)
    }

    @Test
    fun `given RAD mode when equals is pressed then the operation keeps the angle mode`() = runViewModelTest {
        val viewModel = createViewModel(preferences = CalculatorPreferences(angleMode = AngleMode.RAD))

        viewModel.type("1+1=")
        advanceUntilIdle()

        assertEquals(AngleMode.RAD, operations.recorded.single().angleMode)
    }

    @Test
    fun `given result shown when equals is pressed again then nothing new is recorded`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2+3=")
        advanceUntilIdle()

        viewModel.type("==")
        advanceUntilIdle()

        assertEquals(1, operations.recorded.size)
    }

    @Test
    fun `given invalid or empty expression when equals is pressed then nothing is recorded`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("=")
        viewModel.type("2+=")
        viewModel.onEvent(EditEvent.ClearPressed)
        viewModel.type("1÷0=")
        advanceUntilIdle()

        assertEquals(emptyList<Operation>(), operations.recorded)
    }

    @Test
    fun `given result when an operator continues it and equals is pressed then the new operation is a child`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2+3=")
        advanceUntilIdle()

        viewModel.type("×4=")
        advanceUntilIdle()

        val (parent, child) = operations.recorded
        assertEquals("5×4", child.expression)
        assertEquals(0, child.result.compareTo(BigDecimal(20)))
        assertEquals(parent.id, child.parentId)
        assertNull(parent.parentId)
    }

    @Test
    fun `given chain of three when each continues the previous then each parent is the previous operation`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.type("2+3=")
        advanceUntilIdle()
        viewModel.type("×4=")
        advanceUntilIdle()
        viewModel.type("−1=")
        advanceUntilIdle()

        assertEquals(listOf(null, "id-1", "id-2"), operations.recorded.map { it.parentId })
    }

    @Test
    fun `given result when a digit starts a new expression then the operation is a root`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2+3=")
        advanceUntilIdle()

        viewModel.type("7×2=")
        advanceUntilIdle()

        assertNull(operations.recorded.last().parentId)
    }

    @Test
    fun `given result when clear is pressed and a new expression is typed then the operation is a root`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2+3=")
        advanceUntilIdle()

        viewModel.onEvent(EditEvent.ClearPressed)
        viewModel.type("4×2=")
        advanceUntilIdle()

        assertEquals("4×2", operations.recorded.last().expression)
        assertNull(operations.recorded.last().parentId)
    }

    @Test
    fun `given save failure when equals is pressed then the result stays and a message effect is sent`() = runViewModelTest {
        val viewModel = createViewModel()
        val effects = mutableListOf<CalculatorUiEffect>()
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiEffect.toList(effects) }
        operations.failOnRecord = true

        viewModel.type("2+3=")
        advanceUntilIdle()

        assertEquals(listOf(CalculatorUiEffect.ShowMessage(R.string.operation_save_error)), effects)
        assertTrue(viewModel.ready.isResultShown)
        assertEquals(ResultPreview.Value(BigDecimal(5)), viewModel.ready.preview)
        collector.cancel()
    }

    @Test
    fun `given save failure when the result is continued then the next operation is a root`() = runViewModelTest {
        val viewModel = createViewModel()
        operations.failOnRecord = true
        viewModel.type("2+3=")
        advanceUntilIdle()

        operations.failOnRecord = false
        viewModel.type("×4=")
        advanceUntilIdle()

        assertNull(operations.recorded.single().parentId)
    }

    @Test
    fun `given result shown when the process dies and the view model is recreated then the chain continues`() = runViewModelTest {
        val savedStateHandle = SavedStateHandle()
        createViewModel(savedStateHandle).type("2+3=")
        advanceUntilIdle()

        val restored = createViewModel(savedStateHandle)
        restored.type("×4=")
        advanceUntilIdle()

        assertEquals("id-1", operations.recorded.last().parentId)
    }

    @Test
    fun `given continued expression when the process dies before equals then the parent is restored`() = runViewModelTest {
        val savedStateHandle = SavedStateHandle()
        val viewModel = createViewModel(savedStateHandle)
        viewModel.type("2+3=")
        advanceUntilIdle()
        viewModel.type("×4")

        createViewModel(savedStateHandle).type("=")
        advanceUntilIdle()

        assertEquals("id-1", operations.recorded.last().parentId)
        assertEquals("5×4", operations.recorded.last().expression)
    }
}
