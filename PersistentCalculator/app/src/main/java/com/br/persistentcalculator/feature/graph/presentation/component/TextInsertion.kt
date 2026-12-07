package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Troca a seleção por [snippet] e põe o cursor logo depois dele (chips de inserção, R1.2). */
internal fun TextFieldValue.inserting(snippet: String): TextFieldValue {
    val start = minOf(selection.start, selection.end)
    val end = maxOf(selection.start, selection.end)
    val text = text.replaceRange(start, end, snippet)
    return TextFieldValue(text = text, selection = TextRange(start + snippet.length))
}
