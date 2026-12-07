package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction

/** Id estável de cada tecla do painel científico que edita a expressão (`2nd` e `DEG/RAD` são controles, não teclas). */
enum class ScientificKeyId { SIN, COS, TAN, LN, LOG, SQRT, SQUARE, POWER, RECIPROCAL, ABS, FACTORIAL, PI, E, EXP }

/** Tecla visível + `2nd` → [CalculatorKey] (spec 04, R1.2). A UI usa o resultado também para rótulo e descrição falada. */
object ScientificKeyLayout {
    fun resolve(id: ScientificKeyId, isSecondActive: Boolean): CalculatorKey.ScientificKey =
        if (isSecondActive) inverse(id) ?: primary(id) else primary(id)

    fun hasInverse(id: ScientificKeyId): Boolean = inverse(id) != null

    private fun primary(id: ScientificKeyId): CalculatorKey.ScientificKey = when (id) {
        ScientificKeyId.SIN -> CalculatorKey.Function(MathFunction.SIN)
        ScientificKeyId.COS -> CalculatorKey.Function(MathFunction.COS)
        ScientificKeyId.TAN -> CalculatorKey.Function(MathFunction.TAN)
        ScientificKeyId.LN -> CalculatorKey.Function(MathFunction.LN)
        ScientificKeyId.LOG -> CalculatorKey.Function(MathFunction.LOG)
        ScientificKeyId.SQRT -> CalculatorKey.Function(MathFunction.SQRT)
        ScientificKeyId.SQUARE -> CalculatorKey.Square
        ScientificKeyId.POWER -> CalculatorKey.Power
        ScientificKeyId.RECIPROCAL -> CalculatorKey.Reciprocal
        ScientificKeyId.ABS -> CalculatorKey.Function(MathFunction.ABS)
        ScientificKeyId.FACTORIAL -> CalculatorKey.Factorial
        ScientificKeyId.PI -> CalculatorKey.Constant(MathConstant.PI)
        ScientificKeyId.E -> CalculatorKey.Constant(MathConstant.E)
        ScientificKeyId.EXP -> CalculatorKey.ExpOfE
    }

    private fun inverse(id: ScientificKeyId): CalculatorKey.ScientificKey? = when (id) {
        ScientificKeyId.SIN -> CalculatorKey.Function(MathFunction.ASIN)

        ScientificKeyId.COS -> CalculatorKey.Function(MathFunction.ACOS)

        ScientificKeyId.TAN -> CalculatorKey.Function(MathFunction.ATAN)

        ScientificKeyId.LN -> CalculatorKey.ExpOfE

        ScientificKeyId.LOG -> CalculatorKey.TenToThePower

        ScientificKeyId.SQRT -> CalculatorKey.Square

        ScientificKeyId.SQUARE -> CalculatorKey.Function(MathFunction.SQRT)

        ScientificKeyId.POWER, ScientificKeyId.RECIPROCAL, ScientificKeyId.ABS, ScientificKeyId.FACTORIAL,
        ScientificKeyId.PI, ScientificKeyId.E, ScientificKeyId.EXP,
        -> null
    }
}
