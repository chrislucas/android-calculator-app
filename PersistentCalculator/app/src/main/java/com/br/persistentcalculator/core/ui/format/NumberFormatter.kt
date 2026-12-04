package com.br.persistentcalculator.core.ui.format

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Formata números e expressões para exibição (arquitetura §6, spec 03 R4).
 *
 * Resultado: até [MAX_SIGNIFICANT_DIGITS] dígitos significativos, sem zeros à direita, com os separadores do [locale];
 * fora de `[1e-9, 1e12)` usa notação científica (`1.234567E15`). Expressão: só troca o `.` pelo separador do locale.
 * O sinal negativo é o `−` de exibição, o mesmo da expressão. [formatFullResult] usa as mesmas regras sem arredondar
 * (detalhe do histórico, spec 07).
 */
class NumberFormatter(locale: Locale) {
    private val symbols = DecimalFormatSymbols.getInstance(locale).apply { minusSign = DISPLAY_MINUS }

    val decimalSeparator: Char = symbols.decimalSeparator

    fun formatResult(value: BigDecimal): String = format(value.round(SIGNIFICANT))

    /** Todos os dígitos guardados (até 34), sem o corte de [MAX_SIGNIFICANT_DIGITS]. */
    fun formatFullResult(value: BigDecimal): String = format(value)

    private fun format(value: BigDecimal): String {
        if (value.signum() == 0) return ZERO
        val normalized = value.stripTrailingZeros()
        val magnitude = normalized.abs()
        return if (magnitude >= PLAIN_UPPER_LIMIT || magnitude < PLAIN_LOWER_LIMIT) scientific(normalized) else plain(normalized)
    }

    fun formatExpression(expression: String): String = expression.replace(CANONICAL_DECIMAL_POINT, decimalSeparator)

    private fun plain(value: BigDecimal): String = DecimalFormat(PLAIN_PATTERN, symbols).apply {
        maximumFractionDigits = Int.MAX_VALUE
        isGroupingUsed = true
    }.format(value)

    private fun scientific(value: BigDecimal): String {
        val exponent = value.precision() - value.scale() - 1
        val mantissa = value.movePointLeft(exponent).stripTrailingZeros().toPlainString()
            .replace(CANONICAL_DECIMAL_POINT, decimalSeparator)
            .replace(ASCII_MINUS, DISPLAY_MINUS)
        val exponentText = exponent.toString().replace(ASCII_MINUS, DISPLAY_MINUS)
        return "${mantissa}E$exponentText"
    }

    private companion object {
        const val MAX_SIGNIFICANT_DIGITS = 12
        const val ZERO = "0"
        const val PLAIN_PATTERN = "#,##0.#"
        const val CANONICAL_DECIMAL_POINT = '.'
        const val ASCII_MINUS = '-'
        const val DISPLAY_MINUS = '−'
        val SIGNIFICANT = MathContext(MAX_SIGNIFICANT_DIGITS, RoundingMode.HALF_UP)
        val PLAIN_UPPER_LIMIT: BigDecimal = BigDecimal("1E12")
        val PLAIN_LOWER_LIMIT: BigDecimal = BigDecimal("1E-9")
    }
}
