package com.br.persistentcalculator.core.expression.parser

import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.expression.model.Token

/**
 * Valida a sequência de tokens com uma máquina de dois estados (espera operando / espera operador) antes do
 * Shunting Yard, devolvendo o primeiro erro com posição e `isIncomplete`.
 */
internal object SyntaxValidator {
    /** [endPosition]: posição reportada quando falta algo no fim (o tamanho da entrada). */
    fun validate(tokens: List<Token>, endPosition: Int): SyntaxError? {
        if (tokens.isEmpty()) return SyntaxError.EmptyExpression
        return Run(tokens, endPosition).check()
    }

    /**
     * Fechamentos que faltam, do mais interno ao mais externo, olhando só os agrupadores. Vazio quando a
     * expressão está balanceada ou quando acrescentar no fim não a balanceia (fechamento sobrando ou de outro tipo).
     */
    fun missingClosings(tokens: List<Token>): List<GroupingKind> {
        val open = ArrayDeque<GroupingKind>()
        tokens.forEach { token ->
            when {
                token is Token.OpenGroup -> open.addLast(token.kind)
                token is Token.CloseGroup && open.lastOrNull() == token.kind -> open.removeLast()
                token is Token.CloseGroup -> return emptyList()
            }
        }
        return open.reversed()
    }

    private class Run(private val tokens: List<Token>, private val endPosition: Int) {
        private var expectOperand = true
        private val openGroups = ArrayDeque<Token.OpenGroup>()

        fun check(): SyntaxError? {
            tokens.forEachIndexed { index, token ->
                val error = if (expectOperand) onOperandExpected(index, token) else onOperatorExpected(token)
                if (error != null) return error
            }
            return finish()
        }

        private fun onOperandExpected(index: Int, token: Token): SyntaxError? = when (token) {
            is Token.Number, is Token.Constant, is Token.Variable -> {
                expectOperand = false
                null
            }

            is Token.UnaryMinus, is Token.UnaryPlus -> null

            is Token.Function ->
                if ((tokens.getOrNull(index + 1) as? Token.OpenGroup)?.kind == GroupingKind.PARENTHESIS) {
                    null
                } else {
                    SyntaxError.FunctionWithoutParenthesis(token.function, token.position)
                }

            is Token.OpenGroup -> {
                openGroups.addLast(token)
                null
            }

            is Token.CloseGroup -> closeWithoutOperand(tokens.getOrNull(index - 1), token)

            is Token.Binary, is Token.Postfix -> SyntaxError.MissingOperand(token.position, isIncomplete = false)
        }

        private fun onOperatorExpected(token: Token): SyntaxError? = when (token) {
            is Token.Binary -> {
                expectOperand = true
                null
            }

            is Token.Postfix -> null

            is Token.CloseGroup -> close(token)

            // O pós-processador insere a multiplicação implícita e os unários: nada disto chega aqui numa entrada do Lexer.
            is Token.Number, is Token.Constant, is Token.Variable, is Token.Function, is Token.OpenGroup,
            is Token.UnaryMinus, is Token.UnaryPlus,
            -> SyntaxError.UnexpectedCharacter(token.position)
        }

        /** Fecha o último aberto quando é do mesmo tipo. */
        private fun close(token: Token.CloseGroup): SyntaxError? = closingError(token).also { if (it == null) openGroups.removeLast() }

        /** O tipo errado vem antes do grupo vazio: `{)` aponta a troca, não o vazio. */
        private fun closeWithoutOperand(previous: Token?, token: Token.CloseGroup): SyntaxError = closingError(token)
            ?: if (previous is Token.OpenGroup) {
                SyntaxError.EmptyParentheses(previous.position)
            } else {
                SyntaxError.MissingOperand(token.position, isIncomplete = false)
            }

        /** Fechamento sem aberto, ou de outro tipo que o último aberto. */
        private fun closingError(token: Token.CloseGroup): SyntaxError? {
            val open = openGroups.lastOrNull()
            return when {
                open == null -> SyntaxError.UnbalancedParentheses(token.position, isIncomplete = false)
                open.kind != token.kind -> SyntaxError.MismatchedGrouping(token.position, expected = open.kind, found = token.kind)
                else -> null
            }
        }

        private fun finish(): SyntaxError? = when {
            expectOperand -> SyntaxError.MissingOperand(endPosition, isIncomplete = true)
            openGroups.isNotEmpty() -> SyntaxError.UnbalancedParentheses(openGroups.last().position, isIncomplete = true)
            else -> null
        }
    }
}
