package com.br.persistentcalculator.feature.theme.presentation.event

sealed interface ThemeUiEvent {
    /** Toque no botão de tema. A UI informa o tema **visível**, que pode vir do sistema (R3.2). */
    data class Toggled(val isDarkThemeVisible: Boolean) : ThemeUiEvent
}
