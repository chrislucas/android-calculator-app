package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction

/** Símbolos da expressão canônica do editor (os de exibição; o motor os normaliza). */
internal object ExpressionSymbols {
    const val PLUS = '+'
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIVIDE = '÷'
    const val POWER = '^'
    const val DECIMAL_POINT = '.'
    const val OPEN_PARENTHESIS = '('
    const val CLOSE_PARENTHESIS = ')'
    const val OPEN_BRACKET = '['
    const val CLOSE_BRACKET = ']'
    const val OPEN_BRACE = '{'
    const val CLOSE_BRACE = '}'
    const val PERCENT = '%'
    const val FACTORIAL = '!'

    val BINARY_OPERATORS = setOf(PLUS, MINUS, TIMES, DIVIDE, POWER)

    /** Depois destes, `−` é sinal (negativo), não subtração. */
    val SIGN_CONTEXT = setOf(TIMES, DIVIDE, POWER, OPEN_PARENTHESIS, OPEN_BRACKET, OPEN_BRACE)

    /** Caracteres que fecham um operando (além dos dígitos): `) ] }`, `%`, `!` e as constantes `π`, `e`. */
    val OPERAND_END =
        setOf(CLOSE_PARENTHESIS, CLOSE_BRACKET, CLOSE_BRACE, PERCENT, FACTORIAL) + MathConstant.entries.map { it.symbol.single() }

    /** `nome(` de todas as grafias de função, do mais longo ao mais curto (apagar remove o nome inteiro). */
    val FUNCTION_OPENINGS: List<String> = MathFunction.entries
        .flatMap { it.spellings }
        .map { it + OPEN_PARENTHESIS }
        .sortedByDescending { it.length }

    /** Grafia de tecla quando houver (`√`, `sin⁻¹`); senão o nome canônico (`ln`). */
    fun functionText(function: MathFunction): String = function.synonyms.firstOrNull() ?: function.symbol

    fun of(operator: BinaryOperator): Char = when (operator) {
        BinaryOperator.ADD -> PLUS
        BinaryOperator.SUBTRACT -> MINUS
        BinaryOperator.MULTIPLY -> TIMES
        BinaryOperator.DIVIDE -> DIVIDE
        BinaryOperator.POWER -> POWER
    }

    fun isNumberChar(char: Char): Boolean = char.isDigit() || char == DECIMAL_POINT

    fun isOperandEnd(char: Char): Boolean = isNumberChar(char) || char in OPERAND_END

    fun endsWithOperand(text: String): Boolean = text.lastOrNull()?.let(::isOperandEnd) ?: false

    /** O `−` no fim de [text] é sinal (no início ou depois de `× ÷ ^ (`), não subtração. */
    fun endsWithSign(text: String): Boolean = text.lastOrNull() == MINUS && (text.length == 1 || text[text.length - 2] in SIGN_CONTEXT)
}
