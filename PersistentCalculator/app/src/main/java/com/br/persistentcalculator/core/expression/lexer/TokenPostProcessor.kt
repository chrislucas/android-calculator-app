package com.br.persistentcalculator.core.expression.lexer

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.Token

/**
 * Ajusta os tokens do [Lexer] antes da validação:
 *  - `+`/`-` em posição de operando (início, depois de `(`, de operador ou de unário) viram unários;
 *  - multiplicação implícita entre o fim de um operando (número, constante, variável, `)`, pós-fixo) e o
 *    início de outro (número, constante, variável, função, `(`): `2(3)`, `2π`, `3x`, `2sin(30)`.
 */
internal object TokenPostProcessor {
    fun process(tokens: List<Token>): List<Token> {
        val result = ArrayList<Token>(tokens.size * 2)
        tokens.forEach { token ->
            val previous = result.lastOrNull()
            if (endsOperand(previous) && startsOperand(token)) {
                result += Token.Binary(BinaryOperator.MULTIPLY, isImplicit = true, position = token.position)
            }
            result += if (expectsOperand(previous)) asUnary(token) else token
        }
        return result
    }

    private fun asUnary(token: Token): Token = when {
        token !is Token.Binary -> token
        token.operator == BinaryOperator.SUBTRACT -> Token.UnaryMinus(token.position)
        token.operator == BinaryOperator.ADD -> Token.UnaryPlus(token.position)
        else -> token
    }

    private fun expectsOperand(previous: Token?): Boolean = previous == null ||
        previous is Token.OpenGroup ||
        previous is Token.Binary ||
        previous is Token.UnaryMinus ||
        previous is Token.UnaryPlus ||
        previous is Token.Function

    private fun endsOperand(token: Token?): Boolean = token is Token.Number ||
        token is Token.Constant ||
        token is Token.Variable ||
        token is Token.CloseGroup ||
        token is Token.Postfix

    private fun startsOperand(token: Token): Boolean = token is Token.Number ||
        token is Token.Constant ||
        token is Token.Variable ||
        token is Token.Function ||
        token is Token.OpenGroup
}
