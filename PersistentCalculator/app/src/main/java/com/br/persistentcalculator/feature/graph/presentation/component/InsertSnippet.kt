package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.annotation.StringRes
import com.br.persistentcalculator.R

/** Um atalho: o texto inserido (também o rótulo) e a descrição falada quando o símbolo não se lê sozinho. */
internal data class InsertSnippet(val text: String, @param:StringRes val spokenRes: Int?)

/** Atalhos de R1.2, na ordem em que aparecem. */
internal val InsertSnippets: List<InsertSnippet> = listOf(
    InsertSnippet("x", null),
    InsertSnippet("^", R.string.cd_power),
    InsertSnippet("(", R.string.grouping_open_parenthesis),
    InsertSnippet(")", R.string.cd_close_parenthesis),
    InsertSnippet("π", R.string.cd_pi),
    InsertSnippet("e", R.string.cd_e),
    InsertSnippet("sin(", R.string.cd_sin),
    InsertSnippet("cos(", R.string.cd_cos),
    InsertSnippet("tan(", R.string.cd_tan),
    InsertSnippet("√(", R.string.cd_sqrt),
    InsertSnippet("ln(", R.string.cd_ln),
    InsertSnippet("abs(", R.string.cd_abs),
)
