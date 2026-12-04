package com.br.persistentcalculator.feature.calculator.domain.repository

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.calculator.domain.model.CalculatorPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update

/** Preferências em memória. Com `initial = null`, nada é emitido até [emit] (simula a leitura em andamento). */
class FakeCalculatorPreferencesRepository(initial: CalculatorPreferences? = CalculatorPreferences()) : CalculatorPreferencesRepository {
    private val state = MutableStateFlow(initial)

    val current: CalculatorPreferences? get() = state.value

    override val preferences: Flow<CalculatorPreferences> = state.filterNotNull()

    fun emit(preferences: CalculatorPreferences) {
        state.value = preferences
    }

    override suspend fun setAngleMode(angleMode: AngleMode) {
        state.update { (it ?: CalculatorPreferences()).copy(angleMode = angleMode) }
    }

    override suspend fun setScientificPanelVisible(isVisible: Boolean) {
        state.update { (it ?: CalculatorPreferences()).copy(isScientificPanelVisible = isVisible) }
    }
}
