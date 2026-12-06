package com.br.persistentcalculator.feature.theme.presentation.state

/** Tema do app (spec 13). */
sealed class ThemeUiState {
    /** Preferência ainda não lida: nada é desenhado sobre o fundo da janela (R5.2). */
    data object Loading : ThemeUiState()

    /** [savedDarkTheme] `null`: nada escolhido, segue o sistema (R2.2). */
    data class Ready(val savedDarkTheme: Boolean?) : ThemeUiState()
}
