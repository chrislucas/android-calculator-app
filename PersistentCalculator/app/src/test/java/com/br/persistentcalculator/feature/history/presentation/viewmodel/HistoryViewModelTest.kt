package com.br.persistentcalculator.feature.history.presentation.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.testing.FakeTimeProvider
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.history.presentation.effect.HistoryUiEffect
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.DeleteEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.history.presentation.mapper.HistorySectionMapper
import com.br.persistentcalculator.feature.history.presentation.state.DayLabel
import com.br.persistentcalculator.feature.history.presentation.state.HistoryUiState
import java.math.BigDecimal
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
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

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle e UnconfinedTestDispatcher
class HistoryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** 2026-12-04 10:00 UTC; as contas são gravadas 1 min depois uma da outra, todas "hoje". */
    private val clock = FakeTimeProvider(startMillis = 1_796_378_400_000L)
    private val repository = FakeOperationRepository(timeProvider = clock)
    private val mapper = HistorySectionMapper(ZoneOffset.UTC, clock)

    private fun TestScope.createViewModel(applicationScope: CoroutineScope = this) = HistoryViewModel(
        operationRepository = repository,
        sectionMapper = mapper,
        applicationScope = applicationScope,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
    ).also { advanceUntilIdle() }

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private suspend fun record(expression: String, result: String, parentId: String? = null): Operation =
        repository.record(NewOperation(expression, "rpn $expression", BigDecimal(result), AngleMode.DEG, parentId)).also {
            clock.advanceBy(60_000L)
        }

    private fun TestScope.collectEffects(viewModel: HistoryViewModel): MutableList<HistoryUiEffect> {
        val effects = mutableListOf<HistoryUiEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiEffect.toList(effects) }
        return effects
    }

    private val HistoryViewModel.content: HistoryUiState.Content get() = uiState.value as HistoryUiState.Content
    private val HistoryViewModel.visibleIds: List<String> get() = content.sections.flatMap { section -> section.items.map { it.id } }

    @Test
    fun `given view model when created then it is loading until the first read`() = runViewModelTest {
        val viewModel = HistoryViewModel(repository, mapper, this, mainDispatcherRule.testDispatcher)

        assertEquals(HistoryUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `given no operations when loaded then the state is empty`() = runViewModelTest {
        assertEquals(HistoryUiState.Empty, createViewModel().uiState.value)
    }

    @Test
    fun `given operations when loaded then they are grouped by day newest first`() = runViewModelTest {
        val first = record("2+3", "5")
        val second = record("5×4", "20", parentId = first.id)

        val viewModel = createViewModel()

        val section = viewModel.content.sections.single()
        assertEquals(DayLabel.Today, section.day)
        assertEquals(listOf(second.id, first.id), section.items.map { it.id })
        assertEquals(listOf(true, false), section.items.map { it.isContinuation })
        assertNull(viewModel.content.selectedDetail)
    }

    @Test
    fun `given open screen when a new operation is recorded then it appears without reloading`() = runViewModelTest {
        val viewModel = createViewModel()

        val recorded = record("1+1", "2")
        advanceUntilIdle()

        assertEquals(listOf(recorded.id), viewModel.visibleIds)
    }

    @Test
    fun `given item when clicked then the detail opens with rpn and full result and closes on dismiss`() = runViewModelTest {
        val operation = record("1÷3", "0.3333333333333333333333333333333333")
        val viewModel = createViewModel()

        viewModel.onEvent(HistoryUiEvent.ItemClicked(operation.id))
        advanceUntilIdle()
        val detail = viewModel.content.selectedDetail
        viewModel.onEvent(HistoryUiEvent.DetailDismissed)
        advanceUntilIdle()

        assertEquals("rpn 1÷3", detail?.postfixNotation)
        assertEquals(BigDecimal("0.3333333333333333333333333333333333"), detail?.result)
        assertEquals(AngleMode.DEG, detail?.angleMode)
        assertNull(viewModel.content.selectedDetail)
    }

    @Test
    fun `given delete requested when handled then the item hides at once and the database is untouched`() = runViewModelTest {
        val kept = record("2+3", "5")
        val deleted = record("5×4", "20")
        val viewModel = createViewModel()
        val effects = collectEffects(viewModel)

        viewModel.onEvent(DeleteEvent.DeleteRequested(deleted.id))
        advanceUntilIdle()

        assertEquals(listOf(kept.id), viewModel.visibleIds)
        assertEquals(listOf<HistoryUiEffect>(HistoryUiEffect.ShowUndoDelete(deleted.id)), effects)
        assertEquals(emptyList<String>(), repository.deletedIds)
        assertEquals(2, repository.recorded.size)
    }

    @Test
    fun `given pending deletion when undone then the item returns and the database is never touched`() = runViewModelTest {
        val operation = record("2+3", "5")
        val viewModel = createViewModel()

        viewModel.onEvent(DeleteEvent.DeleteRequested(operation.id))
        advanceUntilIdle()
        viewModel.onEvent(DeleteEvent.UndoDeleteClicked(operation.id))
        advanceUntilIdle()
        viewModel.onEvent(DeleteEvent.DeleteSnackbarDismissed(operation.id))
        advanceUntilIdle()

        assertEquals(listOf(operation.id), viewModel.visibleIds)
        assertEquals(emptyList<String>(), repository.deletedIds)
    }

    @Test
    fun `given pending deletion when the snackbar is dismissed then it is deleted in the repository`() = runViewModelTest {
        val operation = record("2+3", "5")
        val viewModel = createViewModel()

        viewModel.onEvent(DeleteEvent.DeleteRequested(operation.id))
        advanceUntilIdle()
        viewModel.onEvent(DeleteEvent.DeleteSnackbarDismissed(operation.id))
        advanceUntilIdle()

        assertEquals(listOf(operation.id), repository.deletedIds)
        assertEquals(HistoryUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `given parent deleted when confirmed then its child stays as a root`() = runViewModelTest {
        val parent = record("2+3", "5")
        val child = record("5×4", "20", parentId = parent.id)
        val viewModel = createViewModel()

        viewModel.onEvent(DeleteEvent.DeleteRequested(parent.id))
        viewModel.onEvent(DeleteEvent.DeleteSnackbarDismissed(parent.id))
        advanceUntilIdle()

        val item = viewModel.content.sections.single().items.single()
        assertEquals(child.id, item.id)
        assertEquals(false, item.isContinuation)
    }

    @Test
    fun `given database failure when a deletion is confirmed then the item returns with a message`() = runViewModelTest {
        val operation = record("2+3", "5")
        val viewModel = createViewModel()
        val effects = collectEffects(viewModel)
        repository.failOnDelete = true

        viewModel.onEvent(DeleteEvent.DeleteRequested(operation.id))
        viewModel.onEvent(DeleteEvent.DeleteSnackbarDismissed(operation.id))
        advanceUntilIdle()

        assertEquals(listOf(operation.id), viewModel.visibleIds)
        assertEquals(HistoryUiEffect.ShowMessage(R.string.history_delete_error), effects.last())
    }

    @Test
    fun `given open detail when its operation is deleted then the detail closes`() = runViewModelTest {
        val kept = record("2+3", "5")
        val deleted = record("5×4", "20")
        val viewModel = createViewModel()

        viewModel.onEvent(HistoryUiEvent.ItemClicked(deleted.id))
        viewModel.onEvent(DeleteEvent.DeleteRequested(deleted.id))
        advanceUntilIdle()

        assertNull(viewModel.content.selectedDetail)
        assertEquals(listOf(kept.id), viewModel.visibleIds)
    }

    @Test
    fun `given pending deletions when the screen is left then they are deleted in the application scope`() = runViewModelTest {
        val first = record("2+3", "5")
        val second = record("5×4", "20")
        val store = ViewModelStore()
        val factory =
            viewModelFactory {
                initializer { HistoryViewModel(repository, mapper, this@runViewModelTest, mainDispatcherRule.testDispatcher) }
            }
        val viewModel = ViewModelProvider.create(store, factory)[HistoryViewModel::class]
        advanceUntilIdle()

        viewModel.onEvent(DeleteEvent.DeleteRequested(first.id))
        viewModel.onEvent(DeleteEvent.DeleteRequested(second.id))
        advanceUntilIdle()
        store.clear()
        advanceUntilIdle()

        assertEquals(setOf(first.id, second.id), repository.deletedIds.toSet())
        assertEquals(emptyList<Operation>(), repository.recorded)
    }

    @Test
    fun `given confirmed clear all when handled then the repository deletes everything`() = runViewModelTest {
        val operation = record("2+3", "5")
        record("5×4", "20")
        val viewModel = createViewModel()
        viewModel.onEvent(DeleteEvent.DeleteRequested(operation.id))

        viewModel.onEvent(DeleteEvent.ClearAllConfirmed)
        advanceUntilIdle()

        assertEquals(1, repository.deleteAllCount)
        assertEquals(HistoryUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `given database failure when clearing all then the list is kept and a message is shown`() = runViewModelTest {
        val first = record("2+3", "5")
        val second = record("5×4", "20")
        val viewModel = createViewModel()
        val effects = collectEffects(viewModel)
        repository.failOnDeleteAll = true

        viewModel.onEvent(DeleteEvent.ClearAllConfirmed)
        advanceUntilIdle()

        assertEquals(listOf(second.id, first.id), viewModel.visibleIds)
        assertEquals(listOf<HistoryUiEffect>(HistoryUiEffect.ShowMessage(R.string.history_clear_error)), effects)
    }

    @Test
    fun `given result when copied then the full plain value is emitted`() = runViewModelTest {
        val third = record("1÷3", "0.3333333333333333333333333333333333")
        val huge = record("10^25", "1E+25")
        val negative = record("2−5", "-3.50")
        val viewModel = createViewModel()
        val effects = collectEffects(viewModel)

        listOf(third, huge, negative).forEach { viewModel.onEvent(HistoryUiEvent.CopyResultClicked(it.id)) }
        advanceUntilIdle()

        assertEquals(
            listOf(
                HistoryUiEffect.CopyToClipboard("0.3333333333333333333333333333333333"),
                HistoryUiEffect.CopyToClipboard("10000000000000000000000000"),
                HistoryUiEffect.CopyToClipboard("-3.5"),
            ),
            effects,
        )
    }

    @Test
    fun `given back pressed when handled then navigate back is emitted`() = runViewModelTest {
        val viewModel = createViewModel()
        val effects = collectEffects(viewModel)

        viewModel.onEvent(HistoryUiEvent.BackPressed)

        assertTrue(effects.single() is HistoryUiEffect.NavigateBack)
    }

    @Test
    fun `given detail actions when continue edit and view chain are clicked then navigation effects carry the id`() = runViewModelTest {
        val operation = record("2+3", "5")
        val viewModel = createViewModel()
        val effects = collectEffects(viewModel)

        viewModel.onEvent(NavigationEvent.ContinueClicked(operation.id, ContinueMode.FROM_RESULT))
        viewModel.onEvent(NavigationEvent.ContinueClicked(operation.id, ContinueMode.EDIT_EXPRESSION))
        viewModel.onEvent(NavigationEvent.ViewLineageClicked(operation.id))

        assertEquals(
            listOf(
                HistoryUiEffect.NavigateToCalculator(operation.id, ContinueMode.FROM_RESULT),
                HistoryUiEffect.NavigateToCalculator(operation.id, ContinueMode.EDIT_EXPRESSION),
                HistoryUiEffect.NavigateToLineage(operation.id),
            ),
            effects,
        )
    }

    @Test
    fun `given operation pending deletion when continue is clicked then nothing is emitted`() = runViewModelTest {
        val operation = record("2+3", "5")
        val viewModel = createViewModel()
        val effects = collectEffects(viewModel)
        viewModel.onEvent(DeleteEvent.DeleteRequested(operation.id))

        viewModel.onEvent(NavigationEvent.ContinueClicked(operation.id, ContinueMode.FROM_RESULT))
        viewModel.onEvent(NavigationEvent.ViewLineageClicked(operation.id))

        assertEquals(listOf<HistoryUiEffect>(HistoryUiEffect.ShowUndoDelete(operation.id)), effects)
    }

    @Test
    fun `given parent with children when loaded then its item shows the count and hidden children are not counted`() = runViewModelTest {
        val parent = record("2+3", "5")
        val first = record("5×4", "20", parentId = parent.id)
        record("5+1", "6", parentId = parent.id)
        val viewModel = createViewModel()
        val countOf = { viewModel.content.sections.flatMap { it.items }.associate { it.id to it.childCount }.getValue(parent.id) }
        val before = countOf()

        viewModel.onEvent(DeleteEvent.DeleteRequested(first.id))
        advanceUntilIdle()

        assertEquals(2 to 1, before to countOf())
    }

    @Test
    fun `given new child recorded while open when observed then the parent count goes up`() = runViewModelTest {
        val parent = record("2+3", "5")
        val viewModel = createViewModel()

        record("5×4", "20", parentId = parent.id)
        advanceUntilIdle()

        assertEquals(1, viewModel.content.sections.flatMap { it.items }.single { it.id == parent.id }.childCount)
    }
}
