package com.br.persistentcalculator.feature.calculator.domain.editor

import java.math.BigDecimal

/** Converte um resultado em texto canônico que o motor lê de volta sem perder dígitos (continuação após `=`, R3.3). */
object ResultSerializer {
    /** Fora de `(-20, 20)` no expoente, a forma simples teria zeros demais: usa a notação `1E+25`, que o lexer aceita. */
    private const val PLAIN_EXPONENT_LIMIT = 20

    fun toCanonical(value: BigDecimal): String {
        val normalized = value.stripTrailingZeros()
        val exponent = normalized.precision() - normalized.scale() - 1
        val text = if (exponent > -PLAIN_EXPONENT_LIMIT && exponent < PLAIN_EXPONENT_LIMIT) {
            normalized.toPlainString()
        } else {
            normalized.toString()
        }
        return text.replace(ASCII_MINUS, ExpressionSymbols.MINUS)
    }

    private const val ASCII_MINUS = '-'
}
