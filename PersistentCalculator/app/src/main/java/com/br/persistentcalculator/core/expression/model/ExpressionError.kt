package com.br.persistentcalculator.core.expression.model

/** Erro tipado do motor, com a posição (índice do caractere na entrada original) quando se aplica. */
sealed interface ExpressionError {
    val position: Int?

    /** Verdadeiro quando a expressão pode ficar válida só acrescentando caracteres no fim (ex.: `2+`, `sin(`). */
    val isIncomplete: Boolean get() = false
}

sealed interface SyntaxError : ExpressionError {
    data object EmptyExpression : SyntaxError {
        override val position: Int? = null
        override val isIncomplete: Boolean = true
    }

    data class UnexpectedCharacter(override val position: Int) : SyntaxError

    data class MalformedNumber(override val position: Int) : SyntaxError

    data class UnknownIdentifier(val name: String, override val position: Int) : SyntaxError

    data class MissingOperand(override val position: Int, override val isIncomplete: Boolean) : SyntaxError

    data class UnbalancedParentheses(override val position: Int, override val isIncomplete: Boolean) : SyntaxError

    data class EmptyParentheses(override val position: Int) : SyntaxError

    /** Fechamento [found] na [position] quando o último agrupador aberto era [expected] (`(2+3]`). */
    data class MismatchedGrouping(override val position: Int, val expected: GroupingKind, val found: GroupingKind) : SyntaxError

    data class FunctionWithoutParenthesis(val function: MathFunction, override val position: Int) : SyntaxError
}

sealed interface MathError : ExpressionError {
    override val position: Int? get() = null

    data object DivisionByZero : MathError

    /** [function] nulo: potência (base negativa com expoente não inteiro) ou fatorial (não inteiro ou negativo). */
    data class DomainError(val function: MathFunction?) : MathError

    data object Overflow : MathError

    data class UndefinedVariable(val name: String) : MathError
}
