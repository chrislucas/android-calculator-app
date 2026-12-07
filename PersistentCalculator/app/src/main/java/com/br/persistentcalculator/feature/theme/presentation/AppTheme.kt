package com.br.persistentcalculator.feature.theme.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.br.persistentcalculator.core.designsystem.reveal.CircularThemeRevealHost
import com.br.persistentcalculator.core.designsystem.reveal.rememberCircularThemeReveal
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.feature.theme.presentation.event.ThemeUiEvent
import com.br.persistentcalculator.feature.theme.presentation.state.ThemeUiState
import com.br.persistentcalculator.feature.theme.presentation.viewmodel.ThemeViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Tema do app inteiro (spec 13, R3.3), na raiz (`MainActivity`). [content] recebe `onToggleTheme(centroDoBotãoNaRaiz)`,
 * que a calculadora chama pelo botão da barra: o círculo do tema novo nasce nesse ponto.
 */
// Sem preview: wrapper sem UI própria.
@Composable
fun AppTheme(viewModel: ThemeViewModel = koinViewModel(), content: @Composable (onToggleTheme: (Offset) -> Unit) -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AppThemeContent(uiState = uiState, onEvent = viewModel::onEvent, content = content)
}

/**
 * - `Loading`: não emite nada; aparece o fundo da janela, que segue o sistema (R5.2).
 * - Nada gravado: segue o sistema ao vivo, porque `isSystemInDarkTheme()` recompõe quando a configuração muda (R2.2).
 * - Toque: manda o tema **visível** ao ViewModel (R3.2) dentro da revelação circular (R4).
 */
// Sem preview: wrapper sem UI própria.
@Composable
internal fun AppThemeContent(
    uiState: ThemeUiState,
    onEvent: (ThemeUiEvent) -> Unit,
    content: @Composable (onToggleTheme: (Offset) -> Unit) -> Unit,
) {
    val ready = uiState as? ThemeUiState.Ready ?: return
    val isDark = ready.savedDarkTheme ?: isSystemInDarkTheme()
    val reveal = rememberCircularThemeReveal()
    val scope = rememberCoroutineScope()
    val visibleIsDark by rememberUpdatedState(isDark)
    val currentOnEvent by rememberUpdatedState(onEvent)
    // Estável entre recomposições: trocar o tema não recompõe o NavHost por causa do callback.
    val onToggleTheme: (Offset) -> Unit = remember(reveal, scope) {
        { originInRoot ->
            if (!reveal.isRunning) {
                scope.launch { reveal.run(originInRoot) { currentOnEvent(ThemeUiEvent.Toggled(isDarkThemeVisible = visibleIsDark)) } }
            }
        }
    }
    SystemBarsAppearanceEffect(isDark)
    PersistentCalculatorTheme(darkTheme = isDark) {
        CircularThemeRevealHost(reveal) { content(onToggleTheme) }
    }
}
