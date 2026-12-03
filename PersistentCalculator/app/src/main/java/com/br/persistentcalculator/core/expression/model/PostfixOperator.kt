package com.br.persistentcalculator.core.expression.model

/** Operadores pós-fixos: aplicam ao operando à esquerda, com a maior precedência. */
enum class PostfixOperator(val symbol: Char) {
    FACTORIAL('!'),
    PERCENT('%'),
    ;

    companion object {
        fun fromSymbol(symbol: Char): PostfixOperator? = entries.firstOrNull { it.symbol == symbol }
    }
}
