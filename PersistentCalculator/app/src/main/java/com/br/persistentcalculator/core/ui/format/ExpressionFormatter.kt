package com.br.persistentcalculator.core.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import com.br.persistentcalculator.core.expression.model.MathFunction

/** Texto exibido e, para cada índice da expressão canônica, o índice correspondente no texto exibido. */
class FormattedExpression(val text: String, private val positions: IntArray) {
    fun displayIndexOf(canonicalIndex: Int): Int = positions[canonicalIndex.coerceIn(0, positions.lastIndex)]
}

/**
 * Expressão canônica (a gravada) → texto de exibição: separador decimal do locale e nomes de função do idioma
 * (`sin(30)` → `sen(30)` em pt-BR). A expressão gravada não muda, então o histórico vale em qualquer idioma.
 *
 * Só troca os nomes que o idioma escreve diferente da grafia preferida do motor; em inglês nenhum nome muda. Como no
 * [Lexer][com.br.persistentcalculator.core.expression.lexer.Lexer], lê da esquerda para a direita e o nome mais longo vence
 * (`asin` e `sin⁻¹` antes de `sin`), então identificadores colados (`esin(`) também são trocados.
 */
class ExpressionFormatter(private val numbers: NumberFormatter, localizedNames: Map<MathFunction, String>) {
    private val replacements: List<Pair<String, String>> = localizedNames
        .filter { (function, name) -> name != function.preferredSpelling }
        .flatMap { (function, name) -> (listOf(function.symbol) + function.synonyms).map { it to name } }
        .sortedByDescending { (spelling, _) -> spelling.length }

    fun format(expression: String): String = formatWithPositions(expression).text

    fun formatWithPositions(expression: String): FormattedExpression {
        val positions = IntArray(expression.length + 1)
        val text = StringBuilder(expression.length)
        var index = 0
        while (index < expression.length) {
            val replacement = replacementAt(expression, index)
            if (replacement == null) {
                positions[index] = text.length
                val char = expression[index]
                text.append(if (char == CANONICAL_DECIMAL_POINT) numbers.decimalSeparator else char)
                index++
            } else {
                val (spelling, name) = replacement
                repeat(spelling.length) { positions[index + it] = text.length }
                text.append(name)
                index += spelling.length
            }
        }
        positions[expression.length] = text.length
        return FormattedExpression(text.toString(), positions)
    }

    /** Notação pós-fixa (`30 sin`, separada por espaços), com os mesmos nomes e separador decimal da expressão. */
    fun formatPostfix(postfix: String): String = postfix.split(WORD_SEPARATOR).joinToString(WORD_SEPARATOR) { word ->
        replacements.firstOrNull { (spelling, _) -> spelling == word }?.second ?: numbers.formatExpression(word)
    }

    private fun replacementAt(expression: String, index: Int): Pair<String, String>? =
        replacements.firstOrNull { (spelling, _) -> expression.startsWith(spelling, index) }

    private companion object {
        const val CANONICAL_DECIMAL_POINT = '.'
        const val WORD_SEPARATOR = " "
    }
}

@Composable
fun rememberExpressionFormatter(): ExpressionFormatter {
    val locale = LocalConfiguration.current.locales[0]
    val names = FunctionNames.localized()
    return remember(locale, names) { ExpressionFormatter(NumberFormatter(locale), names) }
}
