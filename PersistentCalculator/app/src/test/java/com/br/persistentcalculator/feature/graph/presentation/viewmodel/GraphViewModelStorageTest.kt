package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.graph.domain.model.GraphPreferences
import com.br.persistentcalculator.feature.graph.domain.model.StoredGraphFunction
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.repository.FakeGraphFunctionRepository
import com.br.persistentcalculator.feature.graph.domain.repository.FakeGraphPreferencesRepository
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.AnalysisEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ModeEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Gravação e restauração do gráfico no [GraphViewModel] (spec 12, R3). */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle, advanceTimeBy e runCurrent
class GraphViewModelStorageTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val functionRepository = FakeGraphFunctionRepository()
    private val preferencesRepository = FakeGraphPreferencesRepository()

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        functions: FakeGraphFunctionRepository = functionRepository,
        preferences: FakeGraphPreferencesRepository = preferencesRepository,
    ) = graphViewModel(
        mainDispatcher = mainDispatcherRule.testDispatcher,
        savedStateHandle = savedStateHandle,
        functionRepository = functions,
        preferencesRepository = preferences,
    )

    private val GraphViewModel.ready: GraphUiState.Ready get() = uiState.value as GraphUiState.Ready

    private fun GraphViewModel.functionId(index: Int = 0) = ready.functions[index].id

    @Test
    fun `given stored graph when the screen opens without saved state then it loads functions and preferences`() = runViewModelTest {
        val functions = FakeGraphFunctionRepository(
            listOf(StoredGraphFunction("a", "x^2-4", colorIndex = 2, isVisible = true), StoredGraphFunction("b", "abs(", 0, false)),
        )
        val preferences = FakeGraphPreferencesRepository(
            GraphPreferences(viewport = Viewport(-3.0, 3.0, -1.0, 1.0), angleMode = AngleMode.DEG, isAnalysisEnabled = true),
        )
        val viewModel = createViewModel(functions = functions, preferences = preferences)

        assertEquals(GraphUiState.Loading, viewModel.uiState.value)

        runCurrent()
        viewModel.onEvent(ViewportEvent.CanvasSized(WIDTH_PX, HEIGHT_PX))
        advanceUntilIdle()

        val ready = viewModel.ready
        assertEquals(listOf("x^2-4", "abs("), ready.functions.map { it.text })
        assertEquals(listOf(2, 0), ready.functions.map { it.colorIndex })
        assertEquals(listOf(true, false), ready.functions.map { it.isVisible })
        assertEquals(listOf("a"), ready.plots.map { it.functionId })
        assertEquals(Viewport(-3.0, 3.0, -2.4, 2.4), ready.viewport)
        assertEquals(AngleMode.DEG, ready.angleMode)
        assertTrue(ready.isAnalysisEnabled)
        assertEquals(3, ready.analysis!!.functions.single().points.size)
        assertEquals(0, functions.replaceCalls)
    }

    @Test
    fun `given saved state when the screen is recreated then it wins over storage and the screen is ready at once`() = runViewModelTest {
        val handle = SavedStateHandle()
        val first = createViewModel(handle).also { advanceUntilIdle() }
        first.onEvent(FunctionEvent.TextChanged(first.functionId(), "x"))
        advanceUntilIdle()
        val otherStorage = FakeGraphFunctionRepository(listOf(StoredGraphFunction("z", "x^3", 0, true)))

        val recreated = createViewModel(handle, functions = otherStorage)

        assertEquals(listOf("x"), recreated.ready.functions.map { it.text })
        advanceUntilIdle()
        assertEquals(listOf("x"), recreated.ready.functions.map { it.text })
    }

    @Test
    fun `given functions when they change then they are written once 500 ms after the last change`() = runViewModelTest {
        val viewModel = createViewModel().also { advanceUntilIdle() }

        listOf("x", "x^", "x^2").forEach {
            viewModel.onEvent(FunctionEvent.TextChanged(viewModel.functionId(), it))
            advanceTimeBy(200)
        }
        advanceTimeBy(GraphStorage.SAVE_DELAY_MILLIS - 201)
        runCurrent()
        assertEquals(0, functionRepository.replaceCalls)

        advanceTimeBy(2)
        runCurrent()

        assertEquals(1, functionRepository.replaceCalls)
        assertEquals(listOf(StoredGraphFunction(viewModel.functionId(), "x^2", 0, true)), functionRepository.stored)
    }

    @Test
    fun `given app reopened when storage has the last session then the functions come back`() = runViewModelTest {
        val first = createViewModel().also { advanceUntilIdle() }
        first.onEvent(FunctionEvent.TextChanged(first.functionId(), "sin(x)"))
        first.onEvent(FunctionEvent.AddClicked)
        advanceUntilIdle()

        val reopened = createViewModel(SavedStateHandle()).also { advanceUntilIdle() }

        assertEquals(listOf("sin(x)", ""), reopened.ready.functions.map { it.text })
        assertEquals(first.ready.functions.map { it.id }, reopened.ready.functions.map { it.id })
    }

    @Test
    fun `given viewport angle mode and analysis when changed then the viewport waits 500 ms and the others are saved at once`() =
        runViewModelTest {
            val viewModel = createViewModel().also { advanceUntilIdle() }
            viewModel.onEvent(ViewportEvent.CanvasSized(WIDTH_PX, HEIGHT_PX))
            advanceUntilIdle()
            preferencesRepository.savedViewports.clear()

            viewModel.onEvent(ViewportEvent.AnimationFrame(Viewport(-1.0, 1.0, -1.0, 1.0)))
            viewModel.onEvent(ModeEvent.AngleModeToggled)
            viewModel.onEvent(AnalysisEvent.Toggled)
            runCurrent()

            assertTrue(preferencesRepository.savedViewports.isEmpty())
            assertEquals(AngleMode.DEG, preferencesRepository.preferences.angleMode)
            assertTrue(preferencesRepository.preferences.isAnalysisEnabled)

            advanceTimeBy(GraphStorage.SAVE_DELAY_MILLIS + 1)
            runCurrent()

            assertEquals(listOf(Viewport(-1.0, 1.0, -1.0, 1.0)), preferencesRepository.savedViewports)
        }

    @Test
    fun `given clear graphs when dismissed then nothing changes and when confirmed then functions are erased`() = runViewModelTest {
        val viewModel = createViewModel().also { advanceUntilIdle() }
        viewModel.onEvent(FunctionEvent.TextChanged(viewModel.functionId(), "x"))
        viewModel.onEvent(FunctionEvent.AddClicked)
        advanceUntilIdle()

        viewModel.onEvent(FunctionEvent.ClearAllClicked)
        runCurrent()
        assertTrue(viewModel.ready.isClearConfirmationVisible)
        viewModel.onEvent(FunctionEvent.ClearAllDismissed)
        advanceUntilIdle()
        assertFalse(viewModel.ready.isClearConfirmationVisible)
        assertEquals(2, viewModel.ready.functions.size)
        assertEquals(0, functionRepository.clearCalls)

        viewModel.onEvent(FunctionEvent.ClearAllClicked)
        viewModel.onEvent(FunctionEvent.ClearAllConfirmed)
        advanceUntilIdle()

        assertFalse(viewModel.ready.isClearConfirmationVisible)
        val function = viewModel.ready.functions.single()
        assertEquals("", function.text)
        assertEquals(0, function.colorIndex)
        assertEquals(1, functionRepository.clearCalls)
        assertTrue(functionRepository.stored.isEmpty())
    }

    @Test
    fun `given storage that fails to read when the screen opens then it shows a new empty graph`() = runViewModelTest {
        functionRepository.failReads = true

        val viewModel = createViewModel().also { advanceUntilIdle() }

        assertEquals(listOf(""), viewModel.ready.functions.map { it.text })
    }

    @Test
    fun `given storage that fails to write when functions change then the screen keeps working`() = runViewModelTest {
        functionRepository.failWrites = true
        val viewModel = createViewModel().also { advanceUntilIdle() }

        viewModel.onEvent(FunctionEvent.TextChanged(viewModel.functionId(), "x"))
        advanceUntilIdle()

        assertEquals("x", viewModel.ready.functions.single().text)
        assertTrue(functionRepository.stored.isEmpty())
    }

    private companion object {
        const val WIDTH_PX = 1000
        const val HEIGHT_PX = 800
    }
}
