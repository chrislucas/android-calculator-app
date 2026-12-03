package com.br.persistentcalculator.core.expression.model

import java.math.BigDecimal

/** Token com a posição (índice do caractere) de origem na entrada. */
sealed interface Token {
    val position: Int

    data class Number(val value: BigDecimal, override val position: Int) : Token

    data class Constant(val constant: MathConstant, override val position: Int) : Token

    data class Variable(val name: String, override val position: Int) : Token

    /** [isImplicit]: multiplicação inserida pelo pós-processador (`2(3)`, `2π`). */
    data class Binary(val operator: BinaryOperator, val isImplicit: Boolean, override val position: Int) : Token

    data class UnaryMinus(override val position: Int) : Token

    data class UnaryPlus(override val position: Int) : Token

    data class Postfix(val operator: PostfixOperator, override val position: Int) : Token

    data class Function(val function: MathFunction, override val position: Int) : Token

    data class OpenGroup(val kind: GroupingKind, override val position: Int) : Token

    data class CloseGroup(val kind: GroupingKind, override val position: Int) : Token
}
