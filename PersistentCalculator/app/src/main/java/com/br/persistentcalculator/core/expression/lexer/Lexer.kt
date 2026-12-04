package com.br.persistentcalculator.core.expression.lexer

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.PostfixOperator
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.expression.model.Token
import java.math.BigDecimal

/**
 * Quebra a entrada normalizada em tokens com uma única Regex, guardando a posição de cada um.
 *
 * Usa grupos numerados: grupos nomeados (`groups["nome"]`) exigem a API 26 no Android e o minSdk é 24.
 * Identificadores colados (`2πx`, `sinx`) são separados pelo maior prefixo conhecido: função, constante ou
 * variável permitida.
 */
internal object Lexer {
    private const val NUMBER = """\d+(?:\.\d*)?(?:E[+-]?\d+)?|\.\d+(?:E[+-]?\d+)?"""
    private const val IDENTIFIER = """(?:[a-zA-Zπ√]|⁻¹)+"""
    private val TOKEN_REGEX = Regex("""($NUMBER)|($IDENTIFIER)|([+\-*/^])|([!%])|([(\[{])|([)\]}])""")

    private const val GROUP_NUMBER = 1
    private const val GROUP_IDENTIFIER = 2
    private const val GROUP_OPERATOR = 3
    private const val GROUP_POSTFIX = 4
    private const val GROUP_OPEN = 5

    private val FIXED_NAMES: Map<String, (Int) -> Token> = buildMap {
        MathFunction.entries.forEach { function ->
            function.spellings.forEach { put(it) { position: Int -> Token.Function(function, position) } }
        }
        MathConstant.entries.forEach { constant ->
            constant.spellings.forEach { put(it) { position: Int -> Token.Constant(constant, position) } }
        }
    }

    fun tokenize(input: String, allowedVariables: Set<String> = emptySet()): ExpressionResult<List<Token>> {
        val tokens = mutableListOf<Token>()
        var index = 0
        var error: SyntaxError? = null
        while (error == null && index < input.length) {
            if (input[index].isWhitespace()) {
                index++
                continue
            }
            val match = TOKEN_REGEX.matchAt(input, index)
            error = if (match == null) SyntaxError.UnexpectedCharacter(index) else scan(match, input, allowedVariables, tokens)
            index = match?.range?.last?.plus(1) ?: index
        }
        return if (error == null) ExpressionResult.Success(tokens) else ExpressionResult.Failure(error)
    }

    private fun scan(match: MatchResult, input: String, allowedVariables: Set<String>, tokens: MutableList<Token>): SyntaxError? {
        val position = match.range.first
        return when {
            match.groups[GROUP_NUMBER] != null -> number(match.value, position, input.getOrNull(match.range.last + 1), tokens)

            match.groups[GROUP_IDENTIFIER] != null -> identifiers(match.value, position, allowedVariables, tokens)

            else -> {
                tokens += symbol(match, position)
                null
            }
        }
    }

    private fun number(text: String, position: Int, following: Char?, tokens: MutableList<Token>): SyntaxError? {
        if (following == '.' || following?.isDigit() == true) {
            return SyntaxError.MalformedNumber(position + text.length)
        }
        tokens += Token.Number(BigDecimal(text), position)
        return null
    }

    private fun identifiers(text: String, position: Int, allowedVariables: Set<String>, tokens: MutableList<Token>): SyntaxError? {
        var offset = 0
        while (offset < text.length) {
            val rest = text.substring(offset)
            val name = (FIXED_NAMES.keys + allowedVariables)
                .filter { rest.startsWith(it) }
                .maxByOrNull { it.length }
                ?: return SyntaxError.UnknownIdentifier(rest, position + offset)
            tokens += FIXED_NAMES[name]?.invoke(position + offset) ?: Token.Variable(name, position + offset)
            offset += name.length
        }
        return null
    }

    private fun symbol(match: MatchResult, position: Int): Token {
        val char = match.value.single()
        return when {
            match.groups[GROUP_OPERATOR] != null -> Token.Binary(
                checkNotNull(BinaryOperator.fromSymbol(char)),
                isImplicit = false,
                position,
            )

            match.groups[GROUP_POSTFIX] != null -> Token.Postfix(checkNotNull(PostfixOperator.fromSymbol(char)), position)

            match.groups[GROUP_OPEN] != null -> Token.OpenGroup(GroupingKind.entries.first { it.open == char }, position)

            else -> Token.CloseGroup(GroupingKind.entries.first { it.close == char }, position)
        }
    }
}
