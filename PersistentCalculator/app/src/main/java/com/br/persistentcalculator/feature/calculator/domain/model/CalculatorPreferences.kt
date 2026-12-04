package com.br.persistentcalculator.feature.calculator.domain.model

import com.br.persistentcalculator.core.expression.model.AngleMode

/** Preferências da calculadora. Padrão `DEG` (decisão D1 da spec 04) e painel científico fechado. */
data class CalculatorPreferences(val angleMode: AngleMode = AngleMode.DEG, val isScientificPanelVisible: Boolean = false)
