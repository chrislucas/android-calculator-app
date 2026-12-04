package com.br.persistentcalculator.core.expression.model

/** Agrupadores. Cada fechamento só fecha o último aberto do mesmo tipo; funções exigem [PARENTHESIS]. */
enum class GroupingKind(val open: Char, val close: Char) {
    PARENTHESIS('(', ')'),
    BRACKET('[', ']'),
    BRACE('{', '}'),
}
