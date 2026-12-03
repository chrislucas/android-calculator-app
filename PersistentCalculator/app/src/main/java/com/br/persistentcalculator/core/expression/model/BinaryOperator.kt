package com.br.persistentcalculator.core.expression.model

/** Operadores binários. [symbol] é o da entrada normalizada; [displaySymbol], o da notação pós-fixa. */
enum class BinaryOperator(val symbol: Char, val displaySymbol: String, val precedence: Int, val isRightAssociative: Boolean = false) {
    ADD('+', "+", precedence = 1),
    SUBTRACT('-', "-", precedence = 1),
    MULTIPLY('*', "×", precedence = 2),
    DIVIDE('/', "÷", precedence = 2),
    POWER('^', "^", precedence = 4, isRightAssociative = true),
    ;

    companion object {
        /** `-` e `+` unários: abaixo de `^` e acima de `*`/`/` (`-2^2 = -4`). */
        const val UNARY_PRECEDENCE = 3

        fun fromSymbol(symbol: Char): BinaryOperator? = entries.firstOrNull { it.symbol == symbol }
    }
}
