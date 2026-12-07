package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.CLOSE_PARENTHESIS
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols.OPEN_PARENTHESIS
import java.math.BigDecimal

/**
 * Insere um valor da fita da sessão na expressão (spec 06, R2.2), no texto canônico completo (sem perder dígitos).
 * - Resultado exibido: começa uma expressão nova (raiz) com o valor.
 * - Depois de um operando, a multiplicação fica implícita: `3` → `3×5`.
 * - Um negativo depois de algo vai entre parênteses: `2+(−3)`.
 * - Numa continuação, o pai é mantido.
 */
object TapeInsertion {
    fun insert(state: EditorState, value: BigDecimal): EditorState {
        val text = ResultSerializer.toCanonical(value)
        if (state.isResultShown) return EditorState(expression = text)
        val expression = state.expression
        val operand = if (value.signum() < 0 && expression.isNotEmpty()) "$OPEN_PARENTHESIS$text$CLOSE_PARENTHESIS" else text
        val separator = if (ExpressionSymbols.endsWithOperand(expression)) ExpressionSymbols.TIMES.toString() else ""
        return state.copy(expression = expression + separator + operand)
    }
}
