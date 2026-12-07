package com.br.persistentcalculator.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Cores das curvas do gráfico (spec 11, R1.4). O índice `n` é o da função `fₙ₊₁` e aponta para a mesma família de matiz
 * nos dois temas: azul, vermelhão, verde, rosa, laranja, amarelo.
 *
 * - [dark]: paleta Okabe-Ito (Okabe & Ito, 2008), feita para quem tem daltonismo.
 * - [light]: as mesmas famílias, escurecidas para o fundo claro.
 *
 * Checagem no `PlotPaletteTest`:
 * - contraste ≥ 3:1 (WCAG 1.4.11, objeto gráfico) contra os fundos dos dois temas do app e superfícies do Material 3;
 * - distância de cor ΔE76 ≥ 15 entre quaisquer duas cores na visão normal e simulando protanopia, deuteranopia e
 *   tritanopia (Machado, Oliveira e Fernandes, 2009, severidade máxima). Medido: menor ΔE 16,1 na escura e 25,6 na clara.
 *
 * A cor nunca é a única pista: o rótulo `fₙ` acompanha a função na lista e no cursor de leitura.
 */
object PlotPalette {
    const val SIZE = 6
    private const val DARK_BACKGROUND_BELOW = 0.5f

    val dark: List<Color> = listOf(
        Color(0xFF56B4E9),
        Color(0xFFD55E00),
        Color(0xFF009E73),
        Color(0xFFCC79A7),
        Color(0xFFE69F00),
        Color(0xFFF0E442),
    )

    val light: List<Color> = listOf(
        Color(0xFF004E7A),
        Color(0xFFC4734F),
        Color(0xFF329587),
        Color(0xFFE93ACA),
        Color(0xFFE66100),
        Color(0xFF5C4300),
    )

    /** Variante para o fundo onde a curva é desenhada (`CalculatorTheme.colors.background`, spec 13). */
    fun colorsFor(background: Color): List<Color> = if (background.luminance() < DARK_BACKGROUND_BELOW) dark else light

    fun color(index: Int, background: Color): Color = colorsFor(background)[index.mod(SIZE)]
}
