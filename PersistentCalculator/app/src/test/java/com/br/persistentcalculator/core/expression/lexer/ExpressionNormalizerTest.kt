package com.br.persistentcalculator.core.expression.lexer

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressionNormalizerTest {
    @Test
    fun `given display operators when normalized then they become ascii keeping every position`() {
        val input = "2×3÷4−1"

        val normalized = ExpressionNormalizer.normalize(input)

        assertEquals("2*3/4-1", normalized)
        assertEquals(input.length, normalized.length)
    }
}
