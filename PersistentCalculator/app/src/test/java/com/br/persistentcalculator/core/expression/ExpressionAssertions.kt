package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.model.ExpressionError
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import java.math.BigDecimal
import org.junit.Assert.assertEquals

/** Confere o valor **e** a normalização (`stripTrailingZeros`, sem `-0`). */
internal fun assertValue(expected: String, result: ExpressionResult<BigDecimal>, message: String = "") {
    assertEquals(message, ExpressionResult.Success(BigDecimal(expected).stripTrailingZeros()), result)
}

internal fun assertError(expected: ExpressionError, result: ExpressionResult<*>, message: String = "") {
    assertEquals(message, ExpressionResult.Failure(expected), result)
}
