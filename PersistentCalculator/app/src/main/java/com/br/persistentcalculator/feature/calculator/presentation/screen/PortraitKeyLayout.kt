package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

/** Altura do painel científico (sem a margem de baixo) e do teclado básico no retrato estreito. */
internal data class PortraitKeySizes(val panel: Dp, val keyboard: Dp)

/**
 * Divide a altura abaixo da fita, no retrato estreito, entre visor, barra, painel científico e teclado básico.
 *
 * - Painel fechado: o teclado fica com 2/3 do que sobra da barra e o visor com 1/3.
 * - Painel aberto: o painel tem 4 linhas de 48 dp, e o teclado básico, 2/3 do que sobra, mas nunca menos que 5 linhas de
 *   48 dp (alvo de toque). O visor fica com o resto, no mínimo [DISPLAY_MIN].
 * - Sem altura para isso (tela baixa, ou a fita expandida à mão), as 9 linhas dos dois teclados encolhem por igual; abaixo
 *   de [COMPACT_ROW] por linha, o visor também cede, até [DISPLAY_FLOOR].
 *
 * Antes desta regra, o teclado ficava com 2/3 do que sobrava, sem mínimo: num celular de 411 × 891 dp com a fita aberta,
 * as linhas ficavam com uns 36 dp, e o texto das teclas era cortado.
 */
internal object PortraitKeyLayout {
    /** Barra de ferramentas (botões de 48 dp e 4 dp acima e abaixo) e o divisor (0,5 dp e 16 dp de margem). */
    val TOOLBAR_AND_DIVIDER = 56.dp + 16.5.dp

    /** Alvo de toque: altura mínima de uma linha de teclas enquanto houver espaço. */
    val MIN_ROW = 48.dp

    /** Indicador de ângulo (14 sp), expressão (48 sp) e prévia (32 sp). A margem de baixo do visor pode encolher. */
    val DISPLAY_MIN = 128.dp

    /** Em tela baixa, antes de as linhas ficarem menores que [COMPACT_ROW], o visor cede até mostrar só a expressão. */
    private val COMPACT_ROW = 36.dp
    private val DISPLAY_FLOOR = 64.dp

    private const val PANEL_ROWS = 4
    private val PANEL_SPACING = 8.dp

    /** Margem entre o painel e o teclado básico. */
    val PANEL_BOTTOM_MARGIN = 16.dp

    private const val KEYBOARD_ROWS = 5
    private val KEYBOARD_SPACING = 16.dp
    private const val KEYBOARD_SHARE = 2f / 3f

    val PANEL_HEIGHT = rowsHeight(PANEL_ROWS, MIN_ROW, PANEL_SPACING)
    private val KEYBOARD_MIN = rowsHeight(KEYBOARD_ROWS, MIN_ROW, KEYBOARD_SPACING)

    /** Menor altura em que painel e teclado têm linhas de 48 dp e o visor tem [DISPLAY_MIN]. */
    val MIN_HEIGHT_WITH_PANEL = TOOLBAR_AND_DIVIDER + PANEL_HEIGHT + PANEL_BOTTOM_MARGIN + KEYBOARD_MIN + DISPLAY_MIN

    /** [available]: a altura para visor, barra, painel e teclado (tudo abaixo da fita). */
    fun sizes(available: Dp, isPanelVisible: Boolean): PortraitKeySizes {
        val space = max(available - TOOLBAR_AND_DIVIDER, 0.dp)
        val besidePanel = space - PANEL_HEIGHT - PANEL_BOTTOM_MARGIN
        val keyboard = max(KEYBOARD_MIN, besidePanel * KEYBOARD_SHARE)
        return when {
            !isPanelVisible -> PortraitKeySizes(panel = PANEL_HEIGHT, keyboard = space * KEYBOARD_SHARE)
            besidePanel - keyboard >= DISPLAY_MIN -> PortraitKeySizes(panel = PANEL_HEIGHT, keyboard = keyboard)
            besidePanel - KEYBOARD_MIN >= DISPLAY_MIN -> PortraitKeySizes(panel = PANEL_HEIGHT, keyboard = besidePanel - DISPLAY_MIN)
            else -> shrunk(space)
        }
    }

    /** As 9 linhas dos dois teclados com a mesma altura, no que sobra do visor. */
    private fun shrunk(space: Dp): PortraitKeySizes {
        val gaps = PANEL_SPACING * (PANEL_ROWS - 1) + PANEL_BOTTOM_MARGIN + KEYBOARD_SPACING * (KEYBOARD_ROWS - 1)
        fun rowWith(display: Dp) = max((space - display - gaps) / (PANEL_ROWS + KEYBOARD_ROWS), 0.dp)
        val row = rowWith(DISPLAY_MIN).takeIf { it >= COMPACT_ROW } ?: minOf(COMPACT_ROW, rowWith(DISPLAY_FLOOR))
        return PortraitKeySizes(
            panel = rowsHeight(PANEL_ROWS, row, PANEL_SPACING),
            keyboard = rowsHeight(KEYBOARD_ROWS, row, KEYBOARD_SPACING),
        )
    }

    private fun rowsHeight(rows: Int, row: Dp, spacing: Dp): Dp = row * rows + spacing * (rows - 1)
}
