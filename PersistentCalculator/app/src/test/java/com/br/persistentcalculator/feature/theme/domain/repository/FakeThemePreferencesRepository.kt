package com.br.persistentcalculator.feature.theme.domain.repository

import java.io.IOException
import kotlinx.coroutines.flow.MutableSharedFlow

/** Fake em memória: nada é emitido até [emitSaved], para os testes verem o `Loading`. */
class FakeThemePreferencesRepository : ThemePreferencesRepository {
    override val isDarkTheme = MutableSharedFlow<Boolean?>(replay = 1)
    val saved = mutableListOf<Boolean>()
    var failWrites = false

    suspend fun emitSaved(isDark: Boolean?) = isDarkTheme.emit(isDark)

    override suspend fun setDarkTheme(isDark: Boolean) {
        if (failWrites) throw IOException("disco cheio")
        saved += isDark
        isDarkTheme.emit(isDark)
    }
}
