package com.br.persistentcalculator.core.expression.model

import java.math.BigDecimal

/** Constantes com 34 dígitos (DECIMAL128) para o avaliador decimal e o `Double` para os gráficos. */
enum class MathConstant(val symbol: String, val spellings: List<String>, val value: BigDecimal, val doubleValue: Double) {
    PI("π", listOf("π", "pi"), BigDecimal("3.141592653589793238462643383279503"), Math.PI),
    E("e", listOf("e"), BigDecimal("2.718281828459045235360287471352662"), Math.E),
}
