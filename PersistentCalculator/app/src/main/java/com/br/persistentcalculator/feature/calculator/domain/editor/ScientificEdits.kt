package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.FACTORIAL
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.OPEN_PARENTHESIS
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.TIMES

/** Inserção das teclas científicas (spec 04, R1.3 e R1.4). O `^` de `xʸ` é operador e fica no [ExpressionEditor]. */
internal object ScientificEdits {
    private const val SQUARE = "^2"
    private const val RECIPROCAL = "^(−1)"
    private const val EXP_OF_E = "e^("
    private const val TEN_TO_THE_POWER = "10^("

    fun append(expression: String, key: CalculatorKey.ScientificKey): String = when (key) {
        is CalculatorKey.Function -> expression + ExpressionSymbols.functionText(key.function) + OPEN_PARENTHESIS

        is CalculatorKey.Constant -> expression + key.constant.symbol

        CalculatorKey.Square -> appendAfterOperand(expression, SQUARE)

        CalculatorKey.Reciprocal -> appendAfterOperand(expression, RECIPROCAL)

        CalculatorKey.Factorial -> appendAfterOperand(expression, FACTORIAL.toString())

        CalculatorKey.Power -> expression

        // tratado como operador binário pelo ExpressionEditor
        CalculatorKey.ExpOfE -> expression + EXP_OF_E

        // Sem o `×`, `2` + `10^(` viraria o número `210`.
        CalculatorKey.TenToThePower ->
            expression + (if (ExpressionSymbols.endsWithOperand(expression)) TIMES.toString() else "") + TEN_TO_THE_POWER
    }

    /** Depois do `=`: o que abre um operando novo recomeça; pós-fixos e `^` continuam do resultado. */
    fun startsNewExpression(key: CalculatorKey.ScientificKey): Boolean = when (key) {
        is CalculatorKey.Function, is CalculatorKey.Constant, CalculatorKey.ExpOfE, CalculatorKey.TenToThePower -> true
        CalculatorKey.Square, CalculatorKey.Power, CalculatorKey.Reciprocal, CalculatorKey.Factorial -> false
    }

    /** Pós-fixos só valem com operando à esquerda; senão a tecla é ignorada. */
    private fun appendAfterOperand(expression: String, suffix: String): String =
        if (ExpressionSymbols.endsWithOperand(expression)) expression + suffix else expression
}
