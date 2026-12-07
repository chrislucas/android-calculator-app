package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.repository.FakeCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.effect.CalculatorUiEffect
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ContinuationUi
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import org.junit.runner.RunWith

/** Abrir a calculadora continuando de uma operação salva (spec 08, R1). */
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle e UnconfinedTestDispatcher
class CalculatorViewModelContinuationTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val operations = FakeOperationRepository()

    /** Conta as leituras por id e, com [gate], segura a leitura até ele ser completado. */
    private inner class GatedRepository(private val gate: CompletableDeferred<Unit>? = null) : OperationRepository by operations {
        var reads = 0

        override suspend fun getById(id: String): Operation? {
            reads++
            gate?.await()
            return operations.getById(id)
        }
    }

    /** Como a navegação entrega a rota (o `toRoute` decodifica por `Bundle`, por isso Robolectric). */
    private fun route(id: String, mode: ContinueMode) = SavedStateHandle(route = CalculatorRoute(id, mode))

    private fun TestScope.createViewModel(
        savedStateHandle: SavedStateHandle,
        repository: OperationRepository = operations,
        idle: Boolean = true,
    ) = CalculatorViewModel(
        savedStateHandle = savedStateHandle,
        engine = ExpressionEngine(),
        editor = ExpressionEditor(),
        preferencesRepository = FakeCalculatorPreferencesRepository(),
        operationRepository = repository,
        sessionLog = InMemorySessionOperationLog(),
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    ).also { if (idle) advanceUntilIdle() }

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private val CalculatorViewModel.ready: CalculatorUiState.Ready get() = uiState.value as CalculatorUiState.Ready

    private suspend fun saved(expression: String = "2+3", result: String = "5", parentId: String? = null): Operation =
        operations.record(NewOperation(expression, "2 3 +", BigDecimal(result), AngleMode.DEG, parentId))

    private fun CalculatorViewModel.type(keys: String) {
        keys.forEach { key ->
            val event = when (key) {
                in '0'..'9' -> InputEvent.DigitPressed(key.digitToInt())
                '+' -> InputEvent.OperatorPressed(BinaryOperator.ADD)
                '×' -> InputEvent.OperatorPressed(BinaryOperator.MULTIPLY)
                '=' -> CalculatorUiEvent.EqualsPressed
                else -> error("Tecla sem evento: $key")
            }
            onEvent(event)
        }
    }

    private suspend fun newest(): Operation = operations.observeAll().first().first()

    @Test
    fun `given route with an operation when opened then it is Loading until the operation is read`() = runViewModelTest {
        val parent = saved()
        val gate = CompletableDeferred<Unit>()

        val viewModel = createViewModel(route(parent.id, ContinueMode.FROM_RESULT), GatedRepository(gate))

        assertEquals(CalculatorUiState.Loading, viewModel.uiState.value)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals("5" to true, viewModel.ready.expression to viewModel.ready.isResultShown)
        assertNull(viewModel.ready.continuation)
    }

    @Test
    fun `given from result when an operator and equals follow then the new operation is a child of the chosen one`() = runViewModelTest {
        val parent = saved()
        val viewModel = createViewModel(route(parent.id, ContinueMode.FROM_RESULT))

        viewModel.type("×4")
        advanceUntilIdle()
        val banner = viewModel.ready.continuation
        viewModel.type("=")
        advanceUntilIdle()

        assertEquals(ContinuationUi("2+3", BigDecimal(5)), banner)
        assertEquals(Triple("5×4", "20", parent.id), newest().let { Triple(it.expression, it.result.toPlainString(), it.parentId) })
    }

    @Test
    fun `given edit expression when equals is pressed then the edited expression is a child of the chosen one`() = runViewModelTest {
        val parent = saved()
        val viewModel = createViewModel(route(parent.id, ContinueMode.EDIT_EXPRESSION))
        val opened = viewModel.ready

        viewModel.type("+1=")
        advanceUntilIdle()

        assertEquals("2+3" to false, opened.expression to opened.isResultShown)
        assertEquals(ContinuationUi("2+3", BigDecimal(5)), opened.continuation)
        assertEquals(Triple("2+3+1", "6", parent.id), newest().let { Triple(it.expression, it.result.toPlainString(), it.parentId) })
    }

    @Test
    fun `given argument consumed when the view model is recreated then the edit is kept and nothing is read again`() = runViewModelTest {
        val parent = saved()
        val handle = route(parent.id, ContinueMode.EDIT_EXPRESSION)
        val repository = GatedRepository()
        createViewModel(handle, repository).type("+1")

        val recreated = createViewModel(handle, repository)

        assertEquals("2+3+1", recreated.ready.expression)
        assertEquals(1, repository.reads)
        assertEquals(true, handle.get<Boolean>(CalculatorContinuation.KEY_CONSUMED))
    }

    @Test
    fun `given continuation when clear is pressed then the link is gone and the next equals records a root`() = runViewModelTest {
        val parent = saved()
        val viewModel = createViewModel(route(parent.id, ContinueMode.FROM_RESULT))

        viewModel.type("×")
        viewModel.onEvent(EditEvent.ClearPressed)
        viewModel.type("2+3=")
        advanceUntilIdle()

        assertNull(viewModel.ready.continuation)
        assertNull(newest().parentId)
    }

    @Test
    fun `given continuation when it is discarded then the banner goes away and the next equals records a root`() = runViewModelTest {
        val parent = saved()
        val viewModel = createViewModel(route(parent.id, ContinueMode.EDIT_EXPRESSION))

        viewModel.onEvent(EditEvent.DiscardContinuationPressed)
        advanceUntilIdle()
        val afterDiscard = viewModel.ready
        viewModel.type("=")
        advanceUntilIdle()

        assertEquals("2+3" to null, afterDiscard.expression to afterDiscard.continuation)
        assertNull(newest().parentId)
        assertEquals(2, operations.observeAll().first().size)
    }

    @Test
    fun `given the chosen operation was deleted when opened then a message is shown and the calculator opens as it was`() =
        runViewModelTest {
            val effects = mutableListOf<CalculatorUiEffect>()
            val viewModel = createViewModel(route("gone", ContinueMode.FROM_RESULT), idle = false)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiEffect.toList(effects) }

            advanceUntilIdle()

            assertEquals(listOf(CalculatorUiEffect.ShowMessage(R.string.operation_not_found)), effects)
            assertEquals("" to null, viewModel.ready.expression to viewModel.ready.continuation)
        }

    @Test
    fun `given continuation when the parent is deleted meanwhile then the banner goes away`() = runViewModelTest {
        val parent = saved()
        val viewModel = createViewModel(route(parent.id, ContinueMode.EDIT_EXPRESSION))
        val before = viewModel.ready.continuation

        operations.delete(parent.id)
        advanceUntilIdle()

        assertTrue(before != null)
        assertNull(viewModel.ready.continuation)
    }

    @Test
    fun `given no argument when opened then nothing is read and there is no banner`() = runViewModelTest {
        val repository = GatedRepository()

        val viewModel = createViewModel(SavedStateHandle(), repository)

        assertEquals(0, repository.reads)
        assertEquals("" to null, viewModel.ready.expression to viewModel.ready.continuation)
    }
}
