package com.br.persistentcalculator.feature.calculator.domain.repository

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.calculator.domain.model.CalculatorPreferences
import kotlinx.coroutines.flow.Flow

/** Preferências persistidas da calculadora. Falha de leitura vira os padrões; falha de escrita não derruba a tela. */
interface CalculatorPreferencesRepository {
    val preferences: Flow<CalculatorPreferences>

    suspend fun setAngleMode(angleMode: AngleMode)

    suspend fun setScientificPanelVisible(isVisible: Boolean)
}
