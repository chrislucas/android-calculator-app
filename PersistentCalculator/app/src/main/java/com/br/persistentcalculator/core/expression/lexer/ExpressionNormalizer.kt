package com.br.persistentcalculator.core.expression.lexer

/**
 * Troca os símbolos de exibição pelos da entrada do motor (`×` → `*`, `÷` → `/`, `−` → `-`).
 *
 * Só faz trocas de um caractere por um, para que as posições dos erros continuem as do texto original.
 * Sinônimos de tamanho diferente (`sin⁻¹`, `√`, `pi`) são resolvidos pelo [Lexer].
 */
internal object ExpressionNormalizer {
    private val REPLACEMENTS = mapOf('×' to '*', '÷' to '/', '−' to '-')

    fun normalize(input: String): String = buildString(input.length) {
        input.forEach { append(REPLACEMENTS[it] ?: it) }
    }
}
