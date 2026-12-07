package com.br.persistentcalculator.feature.calculator.presentation.state

import java.math.BigDecimal

/** Operação de onde a conta atual continua, para o aviso "continuando de `2+3 = 5`" (spec 08, R1.6). */
data class ContinuationUi(val expression: String, val result: BigDecimal)
