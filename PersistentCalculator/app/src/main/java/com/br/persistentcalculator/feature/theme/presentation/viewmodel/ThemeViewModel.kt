package com.br.persistentcalculator.feature.theme.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.persistentcalculator.feature.theme.domain.repository.ThemePreferencesRepository
import com.br.persistentcalculator.feature.theme.presentation.event.ThemeUiEvent
import com.br.persistentcalculator.feature.theme.presentation.state.ThemeUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Tema do app (spec 13), com o [ThemePreferencesRepository] direto (sem UseCase: só delega a gravação).
 *
 * A troca é **otimista** (D6): a escolha da sessão vai para o [SavedStateHandle] na hora, antes do disco, então o
 * círculo começa no mesmo quadro do toque, uma falha de gravação não desfaz a troca (R2.4) e girar ou perder o processo
 * no meio da animação termina no tema novo (R4.4).
 */
class ThemeViewModel(private val savedStateHandle: SavedStateHandle, private val repository: ThemePreferencesRepository) : ViewModel() {
    private val sessionChoice: StateFlow<Boolean?> = savedStateHandle.getStateFlow(SESSION_CHOICE_KEY, null)
    private var saveJob: Job? = null

    val uiState: StateFlow<ThemeUiState> = combine(repository.isDarkTheme, sessionChoice) { saved, session ->
        ThemeUiState.Ready(savedDarkTheme = session ?: saved)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ThemeUiState.Loading)

    fun onEvent(event: ThemeUiEvent) {
        when (event) {
            is ThemeUiEvent.Toggled -> toggle(isDark = !event.isDarkThemeVisible)
        }
    }

    private fun toggle(isDark: Boolean) {
        savedStateHandle[SESSION_CHOICE_KEY] = isDark
        // Cada gravação espera a anterior: com toques seguidos, o disco termina com o último.
        val previous = saveJob
        saveJob = viewModelScope.launch {
            previous?.join()
            runCatching { repository.setDarkTheme(isDark) }
                .onFailure { Log.w(TAG, "Falha ao gravar o tema; mantido só nesta sessão", it) }
        }
    }

    private companion object {
        const val TAG = "ThemeViewModel"
        const val SESSION_CHOICE_KEY = "theme_session_choice"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
