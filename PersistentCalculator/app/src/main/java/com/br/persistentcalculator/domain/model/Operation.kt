package com.br.persistentcalculator.domain.model

data class Operation(
    val id: Long, // timestamp
    val expression: String, // expressão infix digitada
    val result: Double? = null,
) {

    val isValidExpression: Boolean
        get() = expression.isNotBlank()

    val reversePolishNotation: String

    init {
        reversePolishNotation = fromInfixToPostFix()
    }

    val isValidReversePolishNotation: Boolean
        get() = reversePolishNotation.isNotBlank()

    private fun fromInfixToPostFix(): String = ""

    private fun calculator(): Double? = if (isValidReversePolishNotation) {
        0.0
    } else {
        null
    }
}
