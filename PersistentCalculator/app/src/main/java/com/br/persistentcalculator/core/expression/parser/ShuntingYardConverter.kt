package com.br.persistentcalculator.core.expression.parser

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.Token

/**
 * Shunting Yard: converte tokens infixos **já validados** em notação pós-fixa (RPN).
 *
 * Precedência (maior primeiro): pós-fixos (vão direto para a saída), `^` (direita), unários (direita, prefixos:
 * empilhados sem desempilhar nada), `*`/`/`/implícita (esquerda), `+`/`-` (esquerda). O `+` unário é a
 * identidade e não entra na RPN.
 */
internal object ShuntingYardConverter {
    fun convert(tokens: List<Token>): List<Token> {
        val output = ArrayList<Token>(tokens.size)
        val stack = ArrayDeque<Token>()
        tokens.forEach { token ->
            when (token) {
                is Token.Number, is Token.Constant, is Token.Variable, is Token.Postfix -> output += token

                is Token.Function, is Token.OpenGroup, is Token.UnaryMinus, is Token.UnaryPlus -> stack.addLast(token)

                is Token.Binary -> {
                    while (shouldPop(stack.lastOrNull(), token.operator)) emit(stack.removeLast(), output)
                    stack.addLast(token)
                }

                is Token.CloseGroup -> {
                    while (stack.last() !is Token.OpenGroup) emit(stack.removeLast(), output)
                    stack.removeLast()
                    if (stack.lastOrNull() is Token.Function) output += stack.removeLast()
                }
            }
        }
        while (stack.isNotEmpty()) emit(stack.removeLast(), output)
        return output
    }

    /** RPN legível, para depuração e testes: `2 3 4 × +`, `30 sin`, `2 2 ^ neg`. */
    fun toPostfixNotation(rpn: List<Token>): String = rpn.joinToString(" ") { token ->
        when (token) {
            is Token.Number -> token.value.toPlainString()
            is Token.Constant -> token.constant.symbol
            is Token.Variable -> token.name
            is Token.Binary -> token.operator.displaySymbol
            is Token.UnaryMinus -> "neg"
            is Token.UnaryPlus -> "pos"
            is Token.Postfix -> token.operator.symbol.toString()
            is Token.Function -> token.function.symbol
            is Token.OpenGroup -> token.kind.open.toString()
            is Token.CloseGroup -> token.kind.close.toString()
        }
    }

    private fun shouldPop(top: Token?, incoming: BinaryOperator): Boolean {
        val topPrecedence = when (top) {
            is Token.Binary -> top.operator.precedence
            is Token.UnaryMinus, is Token.UnaryPlus -> BinaryOperator.UNARY_PRECEDENCE
            else -> return false
        }
        return topPrecedence > incoming.precedence || (topPrecedence == incoming.precedence && !incoming.isRightAssociative)
    }

    private fun emit(token: Token, output: MutableList<Token>) {
        if (token !is Token.UnaryPlus) output += token
    }
}
