package com.br.persistentcalculator.core.expression.model

import java.math.BigDecimal

/**
 * Contexto de uma avaliação. As chaves de [variables] são também as variáveis permitidas quando a expressão é
 * avaliada direto por `ExpressionEngine.evaluate`.
 */
data class EvaluationContext(val angleMode: AngleMode = AngleMode.RAD, val variables: Map<String, BigDecimal> = emptyMap())
