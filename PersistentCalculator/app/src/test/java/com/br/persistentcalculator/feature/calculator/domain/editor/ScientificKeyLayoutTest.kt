package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction
import org.junit.Assert.assertEquals
import org.junit.Test

class ScientificKeyLayoutTest {
    private val primary = mapOf(
        ScientificKeyId.SIN to CalculatorKey.Function(MathFunction.SIN),
        ScientificKeyId.COS to CalculatorKey.Function(MathFunction.COS),
        ScientificKeyId.TAN to CalculatorKey.Function(MathFunction.TAN),
        ScientificKeyId.LN to CalculatorKey.Function(MathFunction.LN),
        ScientificKeyId.LOG to CalculatorKey.Function(MathFunction.LOG),
        ScientificKeyId.SQRT to CalculatorKey.Function(MathFunction.SQRT),
        ScientificKeyId.SQUARE to CalculatorKey.Square,
        ScientificKeyId.POWER to CalculatorKey.Power,
        ScientificKeyId.RECIPROCAL to CalculatorKey.Reciprocal,
        ScientificKeyId.ABS to CalculatorKey.Function(MathFunction.ABS),
        ScientificKeyId.FACTORIAL to CalculatorKey.Factorial,
        ScientificKeyId.PI to CalculatorKey.Constant(MathConstant.PI),
        ScientificKeyId.E to CalculatorKey.Constant(MathConstant.E),
        ScientificKeyId.EXP to CalculatorKey.ExpOfE,
    )

    /** R1.2: o que muda com `2nd`; o resto fica igual. */
    private val inverses = mapOf(
        ScientificKeyId.SIN to CalculatorKey.Function(MathFunction.ASIN),
        ScientificKeyId.COS to CalculatorKey.Function(MathFunction.ACOS),
        ScientificKeyId.TAN to CalculatorKey.Function(MathFunction.ATAN),
        ScientificKeyId.LN to CalculatorKey.ExpOfE,
        ScientificKeyId.LOG to CalculatorKey.TenToThePower,
        ScientificKeyId.SQRT to CalculatorKey.Square,
        ScientificKeyId.SQUARE to CalculatorKey.Function(MathFunction.SQRT),
    )

    @Test
    fun `given every key without second function when resolved then the primary key is used`() {
        assertEquals(ScientificKeyId.entries.toSet(), primary.keys)
        ScientificKeyId.entries.forEach { id ->
            assertEquals(id.name, primary.getValue(id), ScientificKeyLayout.resolve(id, isSecondActive = false))
        }
    }

    @Test
    fun `given every key with second function when resolved then inverses replace the primary key`() {
        ScientificKeyId.entries.forEach { id ->
            val expected = inverses[id] ?: primary.getValue(id)

            assertEquals(id.name, expected, ScientificKeyLayout.resolve(id, isSecondActive = true))
        }
    }

    @Test
    fun `given keys when asked then only keys that change with second function have an inverse`() {
        ScientificKeyId.entries.forEach { id -> assertEquals(id.name, id in inverses, ScientificKeyLayout.hasInverse(id)) }
    }
}
