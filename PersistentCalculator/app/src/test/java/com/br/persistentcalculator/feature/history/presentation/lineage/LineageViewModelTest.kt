package com.br.persistentcalculator.feature.history.presentation.lineage

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.navigation.OperationLineageRoute
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.testing.FakeTimeProvider
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tela da cadeia (spec 08, R2). Robolectric: a rota chega pelo `SavedStateHandle` como na navegação. */
@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle e UnconfinedTestDispatcher
class LineageViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = FakeTimeProvider(startMillis = 1_000L)
    private val repository = FakeOperationRepository(timeProvider = clock)

    private fun TestScope.createViewModel(operationId: String) = LineageViewModel(
        savedStateHandle = SavedStateHandle(route = OperationLineageRoute(operationId)),
        operationRepository = repository,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    ).also { advanceUntilIdle() }

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private suspend fun record(expression: String, result: String, parent: Operation? = null): Operation =
        repository.record(NewOperation(expression, "rpn", BigDecimal(result), AngleMode.DEG, parent?.id)).also { clock.advanceBy(10) }

    private fun Operation.node() = LineageNodeUi(id, expression, result)

    private fun TestScope.collectEffects(viewModel: LineageViewModel): MutableList<LineageUiEffect> {
        val effects = mutableListOf<LineageUiEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiEffect.toList(effects) }
        return effects
    }

    private val LineageViewModel.lineage: OperationLineageUi get() = (uiState.value as LineageUiState.Content).lineage

    @Test
    fun `given middle of a chain with three branches when loaded then ancestors children and branch 2 of 3 are shown`() = runViewModelTest {
        val root = record("2+3", "5")
        val first = record("5×2", "10", root)
        val middle = record("5×4", "20", root)
        val last = record("5+1", "6", root)
        val grandchild = record("20−1", "19", middle)

        val viewModel = createViewModel(middle.id)

        assertEquals(
            OperationLineageUi(
                ancestors = listOf(root.node()),
                current = middle.node(),
                children = listOf(grandchild.node()),
                branch = BranchUi(position = 2, total = 3, previousId = first.id, nextId = last.id),
            ),
            viewModel.lineage,
        )
    }

    @Test
    fun `given root when loaded then there is no branch switcher`() = runViewModelTest {
        val root = record("2+3", "5")
        val child = record("5×4", "20", root)

        val viewModel = createViewModel(root.id)

        assertEquals(OperationLineageUi(emptyList(), root.node(), listOf(child.node()), branch = null), viewModel.lineage)
    }

    @Test
    fun `given only child when loaded then there is no branch switcher`() = runViewModelTest {
        val root = record("2+3", "5")
        val only = record("5×4", "20", root)

        assertEquals(null, createViewModel(only.id).lineage.branch)
    }

    @Test
    fun `given unknown id when loaded then it is not found`() = runViewModelTest {
        assertEquals(LineageUiState.NotFound, createViewModel("missing").uiState.value)
    }

    @Test
    fun `given open chain when the operation is deleted then it becomes not found`() = runViewModelTest {
        val root = record("2+3", "5")
        val viewModel = createViewModel(root.id)
        val before = viewModel.uiState.value

        repository.delete(root.id)
        advanceUntilIdle()

        assertEquals(true, before is LineageUiState.Content)
        assertEquals(LineageUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `given first and last branches when moving past the ends then nothing is emitted`() = runViewModelTest {
        val root = record("2+3", "5")
        val first = record("5×2", "10", root)
        val last = record("5+1", "6", root)
        val atFirst = createViewModel(first.id)
        val atLast = createViewModel(last.id)
        val firstEffects = collectEffects(atFirst)
        val lastEffects = collectEffects(atLast)

        atFirst.onEvent(LineageUiEvent.PreviousBranchClicked)
        atFirst.onEvent(LineageUiEvent.NextBranchClicked)
        atLast.onEvent(LineageUiEvent.NextBranchClicked)
        atLast.onEvent(LineageUiEvent.PreviousBranchClicked)

        assertEquals(listOf<LineageUiEffect>(LineageUiEffect.SwitchBranch(last.id)), firstEffects)
        assertEquals(listOf<LineageUiEffect>(LineageUiEffect.SwitchBranch(first.id)), lastEffects)
    }

    @Test
    fun `given chain when an ancestor or child is clicked then its chain is opened and the current one is ignored`() = runViewModelTest {
        val root = record("2+3", "5")
        val middle = record("5×4", "20", root)
        val child = record("20−1", "19", middle)
        val viewModel = createViewModel(middle.id)
        val effects = collectEffects(viewModel)

        viewModel.onEvent(LineageUiEvent.OperationClicked(root.id))
        viewModel.onEvent(LineageUiEvent.OperationClicked(middle.id))
        viewModel.onEvent(LineageUiEvent.OperationClicked(child.id))

        assertEquals(listOf(LineageUiEffect.NavigateToLineage(root.id), LineageUiEffect.NavigateToLineage(child.id)), effects)
    }

    @Test
    fun `given chain when continue back are clicked then the effects carry the current operation`() = runViewModelTest {
        val root = record("2+3", "5")
        val viewModel = createViewModel(root.id)
        val effects = collectEffects(viewModel)

        viewModel.onEvent(LineageUiEvent.ContinueClicked(ContinueMode.FROM_RESULT))
        viewModel.onEvent(LineageUiEvent.ContinueClicked(ContinueMode.EDIT_EXPRESSION))
        viewModel.onEvent(LineageUiEvent.BackClicked)

        assertEquals(
            listOf(
                LineageUiEffect.NavigateToCalculator(root.id, ContinueMode.FROM_RESULT),
                LineageUiEffect.NavigateToCalculator(root.id, ContinueMode.EDIT_EXPRESSION),
                LineageUiEffect.NavigateBack,
            ),
            effects,
        )
    }

    @Test
    fun `given open chain when a new child is recorded then it appears`() = runViewModelTest {
        val root = record("2+3", "5")
        val viewModel = createViewModel(root.id)

        val child = record("5×4", "20", root)
        advanceUntilIdle()

        assertEquals(listOf(child.node()), viewModel.lineage.children)
    }
}
