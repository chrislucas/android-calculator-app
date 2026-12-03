package com.br.persistentcalculator.core.expression.model

/** Agrupadores. A spec 09 acrescenta colchetes e chaves. */
enum class GroupingKind(val open: Char, val close: Char) {
    PARENTHESIS('(', ')'),
}
