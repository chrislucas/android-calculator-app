package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.editor.ScientificKeyId
import com.br.persistentcalculator.feature.calculator.domain.model.CalculatorPreferences
import com.br.persistentcalculator.feature.calculator.domain.repository.FakeCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.effect.CalculatorUiEffect
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.ScientificEvent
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

    /** Cria e deixa a leitura inicial das preferências acontecer (a tela só mostra o teclado depois dela). */
    private fun TestScope.createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        preferencesRepository: FakeCalculatorPreferencesRepository = FakeCalculatorPreferencesRepository(),
    ) = CalculatorViewModel(
        savedStateHandle = savedStateHandle,
        engine = ExpressionEngine(),
        editor = ExpressionEditor(),
        preferencesRepository = preferencesRepository,
        operationRepository = FakeOperationRepository(),
        sessionLog = InMemorySessionOperationLog(),
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    ).also { advanceUntilIdle() }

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

        // Desde a spec 06 o estado diz se há o que desfazer: houve edições antes do `5`.
        assertEquals(
            CalculatorUiState.Ready(expression = "5", preview = ResultPreview.None, isResultShown = false, canUndo = true),
            viewModel.ready,
        )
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

    // --- Spec 04: modo científico ---

    /** Digita `sin(30)` pelas teclas: função, dígitos e o `( )` que fecha. */
    private fun CalculatorViewModel.typeSinOf30() {
        onEvent(ScientificEvent.KeyPressed(ScientificKeyId.SIN))
        type("30)")
    }

    @Test
    fun `given preferences not read yet when observed then state is loading until they arrive`() = runViewModelTest {
        val repository = FakeCalculatorPreferencesRepository(initial = null)
        val viewModel = createViewModel(preferencesRepository = repository)
        advanceUntilIdle()
        val beforeRead = viewModel.uiState.value

        repository.emit(CalculatorPreferences(angleMode = AngleMode.RAD, isScientificPanelVisible = true))
        advanceUntilIdle()

        assertEquals(CalculatorUiState.Loading, beforeRead)
        assertEquals(AngleMode.RAD, viewModel.ready.angleMode)
        assertTrue(viewModel.ready.isScientificPanelVisible)
    }

    @Test
    fun `given sin of 30 when previewed in DEG and RAD then each mode gives its value`() = runViewModelTest {
        val degrees = createViewModel(preferencesRepository = FakeCalculatorPreferencesRepository(CalculatorPreferences(AngleMode.DEG)))
        val radians = createViewModel(preferencesRepository = FakeCalculatorPreferencesRepository(CalculatorPreferences(AngleMode.RAD)))

        degrees.typeSinOf30()
        radians.typeSinOf30()
        advanceUntilIdle()

        assertEquals("sin(30)", degrees.ready.expression)
        assertEquals(0, (degrees.ready.preview as ResultPreview.Value).value.compareTo(BigDecimal("0.5")))
        assertEquals(0, (radians.ready.preview as ResultPreview.Value).value.compareTo(BigDecimal("-0.988031624092862")))
    }

    @Test
    fun `given preview in DEG when angle mode is toggled then preview is recalculated and the mode is saved`() = runViewModelTest {
        val repository = FakeCalculatorPreferencesRepository()
        val viewModel = createViewModel(preferencesRepository = repository)
        viewModel.typeSinOf30()
        advanceUntilIdle()

        viewModel.onEvent(ScientificEvent.AngleModeToggled)
        advanceUntilIdle()

        assertEquals(AngleMode.RAD, repository.current?.angleMode)
        assertEquals(AngleMode.RAD, viewModel.ready.angleMode)
        assertEquals(0, (viewModel.ready.preview as ResultPreview.Value).value.compareTo(BigDecimal("-0.988031624092862")))
    }

    @Test
    fun `given sin of 30 in DEG when equals is pressed then the result uses degrees`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.typeSinOf30()

        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        assertTrue(viewModel.ready.isResultShown)
        assertEquals(0, (viewModel.ready.preview as ResultPreview.Value).value.compareTo(BigDecimal("0.5")))
    }

    @Test
    fun `given second function active when a function key is pressed then the inverse is inserted and second turns off`() =
        runViewModelTest {
            val viewModel = createViewModel()

            viewModel.onEvent(ScientificEvent.SecondFunctionToggled)
            advanceUntilIdle()
            val activeBefore = viewModel.ready.isSecondFunctionActive
            viewModel.onEvent(ScientificEvent.KeyPressed(ScientificKeyId.SIN))
            advanceUntilIdle()

            assertTrue(activeBefore)
            assertEquals("sin⁻¹(", viewModel.ready.expression)
            assertFalse(viewModel.ready.isSecondFunctionActive)
        }

    @Test
    fun `given second function active when toggled again then it turns off`() = runViewModelTest {
        val viewModel = createViewModel()

        viewModel.onEvent(ScientificEvent.SecondFunctionToggled)
        viewModel.onEvent(ScientificEvent.SecondFunctionToggled)
        advanceUntilIdle()

        assertFalse(viewModel.ready.isSecondFunctionActive)
    }

    @Test
    fun `given closed panel when panel is toggled then it opens and the choice is saved`() = runViewModelTest {
        val repository = FakeCalculatorPreferencesRepository()
        val viewModel = createViewModel(preferencesRepository = repository)
        advanceUntilIdle()

        viewModel.onEvent(ScientificEvent.ScientificPanelToggled)
        advanceUntilIdle()

        assertTrue(viewModel.ready.isScientificPanelVisible)
        assertEquals(true, repository.current?.isScientificPanelVisible)
    }

    @Test
    fun `given function typed when backspace is pressed then the whole function goes`() = runViewModelTest {
        val viewModel = createViewModel()
        viewModel.type("2")
        viewModel.onEvent(ScientificEvent.KeyPressed(ScientificKeyId.LOG))

        viewModel.onEvent(EditEvent.BackspacePressed)
        advanceUntilIdle()

        assertEquals("2", viewModel.ready.expression)
    }

    @Test
    fun `given preferences not read yet when equals is pressed then nothing is evaluated with a guessed mode`() = runViewModelTest {
        val repository = FakeCalculatorPreferencesRepository(initial = null)
        val viewModel = createViewModel(preferencesRepository = repository)
        viewModel.type("2+3")
        viewModel.onEvent(CalculatorUiEvent.EqualsPressed)
        advanceUntilIdle()

        repository.emit(CalculatorPreferences(angleMode = AngleMode.RAD))
        advanceUntilIdle()

        assertFalse(viewModel.ready.isResultShown)
        assertEquals(ResultPreview.Value(BigDecimal(5)), viewModel.ready.preview)
    }
}
