package com.br.persistentcalculator.feature.theme.domain.repository

import kotlinx.coroutines.flow.Flow

/** Escolha de tema do usuário (spec 13, R2): um booleano, `true` = escuro. */
interface ThemePreferencesRepository {
    /** `null` enquanto nada foi gravado: o app segue o tema do sistema (R2.2). */
    val isDarkTheme: Flow<Boolean?>

    suspend fun setDarkTheme(isDark: Boolean)
}
