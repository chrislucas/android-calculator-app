package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.CLOSE_PARENTHESIS
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.DECIMAL_POINT
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.MINUS
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.OPEN_PARENTHESIS
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.PERCENT
import java.math.BigDecimal

/**
 * Edição da expressão tecla a tecla (spec 03, R1 e R3.3). Puro e sem estado: recebe um [EditorState] e devolve outro.
 * Não valida a expressão inteira (isso é do motor); só impede entradas que nunca fariam sentido no ponto do cursor.
 */
class ExpressionEditor {
    fun press(state: EditorState, key: CalculatorKey): EditorState {
        if (state.isResultShown) return pressAfterResult(state, key)
        val expression = state.expression
        val edited = when (key) {
            is CalculatorKey.Digit -> appendDigit(expression, key.value)
            CalculatorKey.DecimalPoint -> appendDecimalPoint(expression)
            is CalculatorKey.Operator -> appendOperator(expression, key.operator)
            CalculatorKey.Parenthesis -> appendParenthesis(expression)
            is CalculatorKey.OpenGroup -> expression + key.kind.open
            CalculatorKey.Percent -> appendPercent(expression)
            CalculatorKey.ToggleSign -> toggleSign(expression)
            CalculatorKey.Power -> appendOperator(expression, BinaryOperator.POWER)
            is CalculatorKey.ScientificKey -> ScientificEdits.append(expression, key)
        }
        return EditorState(expression = edited, parentOperationId = state.parentOperationId)
    }

    /**
     * Apaga um caractere; uma função no fim (`sin(`, `√(`) sai inteira (spec 04, R1.5). Apagar com o resultado exibido edita
     * a conta anterior, então a expressão vira raiz; numa continuação, o pai fica enquanto sobrar algo dela.
     */
    fun backspace(state: EditorState): EditorState {
        val expression = state.expression
        val functionOpening = ExpressionSymbols.FUNCTION_OPENINGS.firstOrNull { expression.endsWith(it) }
        val edited = expression.dropLast(functionOpening?.length ?: 1)
        val parentId = state.parentOperationId.takeUnless { state.isResultShown || edited.isEmpty() }
        return EditorState(expression = edited, parentOperationId = parentId)
    }

    fun clear(): EditorState = EditorState()

    /** `=` bem-sucedido; [operationId] é a operação gravada (nulo se a gravação falhou: continuar dela gera raiz). */
    fun showResult(state: EditorState, result: BigDecimal, operationId: String? = null): EditorState =
        state.copy(isResultShown = true, lastResult = result, lastOperationId = operationId)

    /**
     * R3.3: dígito, ponto, `(`, função, constante, `eˣ` e `10ˣ` começam outra expressão; operadores e pós-fixos continuam a
     * partir do resultado completo.
     */
    private fun pressAfterResult(state: EditorState, key: CalculatorKey): EditorState {
        val continued = state.lastResult?.let(ResultSerializer::toCanonical) ?: state.expression
        val startsNew = when (key) {
            is CalculatorKey.Digit, CalculatorKey.DecimalPoint, CalculatorKey.Parenthesis, is CalculatorKey.OpenGroup -> true
            is CalculatorKey.Operator, CalculatorKey.Percent, CalculatorKey.ToggleSign -> false
            is CalculatorKey.ScientificKey -> ScientificEdits.startsNewExpression(key)
        }
        val next = if (startsNew) EditorState() else EditorState(expression = continued, parentOperationId = state.lastOperationId)
        return press(next, key)
    }

    private fun appendDigit(expression: String, digit: Int): String {
        val currentNumber = expression.takeLastWhile(ExpressionSymbols::isNumberChar)
        return if (currentNumber == ZERO) expression.dropLast(1) + digit else expression + digit
    }

    private fun appendDecimalPoint(expression: String): String {
        val currentNumber = expression.takeLastWhile(ExpressionSymbols::isNumberChar)
        return when {
            DECIMAL_POINT in currentNumber -> expression
            currentNumber.isEmpty() -> expression + ZERO + DECIMAL_POINT
            else -> expression + DECIMAL_POINT
        }
    }

    /** R1.3: substitui o operador anterior; `−` depois de `× ÷ (` é sinal; sem operando antes, só `−` entra. */
    private fun appendOperator(expression: String, operator: BinaryOperator): String {
        val symbol = ExpressionSymbols.of(operator)
        val trailingOperators = expression.takeLastWhile { it in ExpressionSymbols.BINARY_OPERATORS }
        val base = expression.dropLast(trailingOperators.length)
        return when {
            !ExpressionSymbols.endsWithOperand(base) -> if (symbol == MINUS &&
                trailingOperators.isEmpty()
            ) {
                expression + MINUS
            } else {
                expression
            }

            trailingOperators.isEmpty() -> expression + symbol

            symbol == MINUS && trailingOperators.last() in ExpressionSymbols.SIGN_CONTEXT -> expression + MINUS

            symbol == MINUS && trailingOperators.length > 1 -> expression

            else -> base + symbol
        }
    }

    /**
     * R1.4: fecha quando há agrupador aberto e o último elemento fecha um operando; senão abre `(`. Fecha com o tipo do
     * último aberto (spec 09, R2.4): `]` quando ele é `[`.
     */
    private fun appendParenthesis(expression: String): String {
        val lastOpen = GroupingMatcher.openGroupings(expression).lastOrNull()
        return expression + if (lastOpen != null && ExpressionSymbols.endsWithOperand(expression)) lastOpen.kind.close else OPEN_PARENTHESIS
    }

    private fun appendPercent(expression: String): String =
        if (ExpressionSymbols.endsWithOperand(expression)) expression + PERCENT else expression

    /** R1.6: `5+3` → `5+(−3)` → `5+3`; `−3` → `3`; sem número no fim, insere `(−`. */
    private fun toggleSign(expression: String): String {
        val closed = expression.lastOrNull() == CLOSE_PARENTHESIS
        val body = if (closed) expression.dropLast(1) else expression
        val number = body.takeLastWhile(ExpressionSymbols::isNumberChar)
        val beforeNumber = body.dropLast(number.length)
        return when {
            number.isEmpty() -> expression + NEGATIVE_GROUP
            beforeNumber.endsWith(NEGATIVE_GROUP) -> beforeNumber.dropLast(NEGATIVE_GROUP.length) + number
            closed -> expression + NEGATIVE_GROUP
            ExpressionSymbols.endsWithSign(beforeNumber) -> beforeNumber.dropLast(1) + number
            else -> "$beforeNumber$NEGATIVE_GROUP$number$CLOSE_PARENTHESIS"
        }
    }

    private companion object {
        const val ZERO = "0"
        val NEGATIVE_GROUP = "$OPEN_PARENTHESIS$MINUS"
    }
}
