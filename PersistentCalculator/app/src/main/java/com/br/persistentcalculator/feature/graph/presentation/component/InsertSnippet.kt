package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.annotation.StringRes
import com.br.persistentcalculator.R

/**
 * Um atalho: [id] estável (para a `testTag`, igual em todos os idiomas), o texto inserido, que também é o rótulo, e a
 * descrição falada quando o símbolo não se lê sozinho. `sin(` e `tan(` seguem o idioma (`sen(`, `tg(` em pt-BR), e o
 * motor aceita as duas grafias.
 */
internal data class InsertSnippet(val id: String, @param:StringRes val textRes: Int, @param:StringRes val spokenRes: Int?)

/** Atalhos de R1.2, na ordem em que aparecem. */
internal val InsertSnippets: List<InsertSnippet> = listOf(
    InsertSnippet("x", R.string.graph_chip_x, null),
    InsertSnippet("^", R.string.graph_chip_power, R.string.cd_power),
    InsertSnippet("(", R.string.graph_chip_open_parenthesis, R.string.grouping_open_parenthesis),
    InsertSnippet(")", R.string.graph_chip_close_parenthesis, R.string.cd_close_parenthesis),
    InsertSnippet("π", R.string.graph_chip_pi, R.string.cd_pi),
    InsertSnippet("e", R.string.graph_chip_e, R.string.cd_e),
    InsertSnippet("sin(", R.string.graph_chip_sin, R.string.cd_sin),
    InsertSnippet("cos(", R.string.graph_chip_cos, R.string.cd_cos),
    InsertSnippet("tan(", R.string.graph_chip_tan, R.string.cd_tan),
    InsertSnippet("√(", R.string.graph_chip_sqrt, R.string.cd_sqrt),
    InsertSnippet("ln(", R.string.graph_chip_ln, R.string.cd_ln),
    InsertSnippet("abs(", R.string.graph_chip_abs, R.string.cd_abs),
)
