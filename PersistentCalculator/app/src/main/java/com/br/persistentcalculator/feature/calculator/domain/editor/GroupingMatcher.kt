package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.GroupingKind

/**
 * Pares de agrupadores na expressão do editor (spec 09), por índice de caractere: o `( )` inteligente fecha o último aberto
 * e o visor realça o par de um fechamento. Um fechamento só fecha o último aberto do mesmo tipo; o de outro tipo ou sem
 * aberto não fecha nada (o motor é que aponta o erro).
 */
internal object GroupingMatcher {
    data class OpenGrouping(val index: Int, val kind: GroupingKind)

    /** Agrupadores ainda abertos, do mais externo ao mais interno. */
    fun openGroupings(expression: String): List<OpenGrouping> = scan(expression, expression.length)

    /** Índice do aberto que o fechamento em [closeIndex] fecha; nulo se ali não há fechamento ou se ele não casa. */
    fun matchingOpen(expression: String, closeIndex: Int): Int? {
        val kind = expression.getOrNull(closeIndex)?.let(::closingKind) ?: return null
        return scan(expression, closeIndex).lastOrNull()?.takeIf { it.kind == kind }?.index
    }

    /** Pilha de abertos antes de [endIndex] (exclusivo). */
    private fun scan(expression: String, endIndex: Int): List<OpenGrouping> {
        val open = ArrayDeque<OpenGrouping>()
        for (index in 0 until endIndex) {
            val char = expression[index]
            val opening = GroupingKind.entries.firstOrNull { it.open == char }
            val closing = closingKind(char)
            when {
                opening != null -> open.addLast(OpenGrouping(index, opening))
                closing != null && closing == open.lastOrNull()?.kind -> open.removeLast()
            }
        }
        return open
    }

    private fun closingKind(char: Char): GroupingKind? = GroupingKind.entries.firstOrNull { it.close == char }
}
