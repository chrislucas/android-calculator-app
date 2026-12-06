package com.br.persistentcalculator.feature.theme.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.theme.domain.repository.FakeThemePreferencesRepository
import com.br.persistentcalculator.feature.theme.presentation.event.ThemeUiEvent
import com.br.persistentcalculator.feature.theme.presentation.state.ThemeUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class ThemeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeThemePreferencesRepository()

    /** `WhileSubscribed`: o estado só anda com alguém coletando, como a tela faz. */
    private fun TestScope.subscribedViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()): ThemeViewModel {
        val viewModel = ThemeViewModel(savedStateHandle, repository)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `given preference not read yet when observed then state is loading`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = subscribedViewModel()

        assertEquals(ThemeUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `given nothing saved when read then the app follows the system`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = subscribedViewModel()

        repository.emitSaved(null)
        runCurrent()

        assertEquals(ThemeUiState.Ready(savedDarkTheme = null), viewModel.uiState.value)
    }

    @Test
    fun `given saved choice when read then it wins`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = subscribedViewModel()

        repository.emitSaved(false)
        runCurrent()

        assertEquals(ThemeUiState.Ready(savedDarkTheme = false), viewModel.uiState.value)
    }

    @Test
    fun `given light visible when toggled then dark is shown and saved`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = subscribedViewModel()
        repository.emitSaved(null)
        runCurrent()

        viewModel.onEvent(ThemeUiEvent.Toggled(isDarkThemeVisible = false))
        runCurrent()

        assertEquals(ThemeUiState.Ready(savedDarkTheme = true), viewModel.uiState.value)
        assertEquals(listOf(true), repository.saved)
    }

    @Test
    fun `given dark visible from the system when toggled then light is saved`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = subscribedViewModel()
        repository.emitSaved(null)
        runCurrent()

        viewModel.onEvent(ThemeUiEvent.Toggled(isDarkThemeVisible = true))
        runCurrent()

        assertEquals(ThemeUiState.Ready(savedDarkTheme = false), viewModel.uiState.value)
        assertEquals(listOf(false), repository.saved)
    }

    @Test
    fun `given write failure when toggled then the new theme stays for the session`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = subscribedViewModel()
        repository.emitSaved(false)
        repository.failWrites = true
        runCurrent()

        viewModel.onEvent(ThemeUiEvent.Toggled(isDarkThemeVisible = false))
        runCurrent()

        assertEquals(ThemeUiState.Ready(savedDarkTheme = true), viewModel.uiState.value)
    }

    @Test
    fun `given several toggles when saved then the writes keep the order of the taps`() = runTest(mainDispatcherRule.testDispatcher) {
        val viewModel = subscribedViewModel()
        repository.emitSaved(null)
        runCurrent()

        viewModel.onEvent(ThemeUiEvent.Toggled(isDarkThemeVisible = false))
        viewModel.onEvent(ThemeUiEvent.Toggled(isDarkThemeVisible = true))
        viewModel.onEvent(ThemeUiEvent.Toggled(isDarkThemeVisible = false))
        runCurrent()

        assertEquals(listOf(true, false, true), repository.saved)
        assertEquals(ThemeUiState.Ready(savedDarkTheme = true), viewModel.uiState.value)
    }

    @Test
    fun `given process death after a toggle when recreated then the toggled theme is restored`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val savedStateHandle = SavedStateHandle()
            val first = subscribedViewModel(savedStateHandle)
            repository.emitSaved(null)
            repository.failWrites = true
            runCurrent()
            first.onEvent(ThemeUiEvent.Toggled(isDarkThemeVisible = false))
            runCurrent()

            val restored = subscribedViewModel(SavedStateHandle(savedStateHandle.keys().associateWith { savedStateHandle[it] }))

            assertEquals(ThemeUiState.Ready(savedDarkTheme = true), restored.uiState.value)
        }
}
