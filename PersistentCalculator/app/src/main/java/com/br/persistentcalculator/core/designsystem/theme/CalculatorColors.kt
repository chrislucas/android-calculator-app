package com.br.persistentcalculator.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Cores do app por **papel** (spec 13, R1.1). As telas leem `CalculatorTheme.colors.<papel>` e nunca uma cor fixa
 * (R1.6); as paletas ficam em [CalculatorPalettes]. O `MaterialTheme.colorScheme` é derivado destes papéis.
 */
@Immutable
data class CalculatorColors(
    val isDark: Boolean,
    /** Fundo das telas e do gráfico. */
    val background: Color,
    /** Teclas, cartões e chips. */
    val keySurface: Color,
    /** Etiqueta do cursor do gráfico e faixas sobre conteúdo (translúcida). */
    val overlaySurface: Color,
    /** Texto e ícones principais. */
    val content: Color,
    /** Texto secundário. */
    val contentMuted: Color,
    /** Ícones desabilitados; isento de contraste (WCAG 1.4.3). */
    val contentDisabled: Color,
    /** Roxo: operadores, `=`, destaques. */
    val accent: Color,
    val onAccent: Color,
    /** Realce do par de agrupadores e seleção. */
    val accentContainer: Color,
    /** Bege: funções científicas, ícones da barra e fechamentos fantasmas. */
    val accentSecondary: Color,
    val error: Color,
    /** Ícone sobre o fundo de [error]. */
    val onError: Color,
    /** Bordas de chips e campos (≥ 3:1 sobre o fundo). */
    val outline: Color,
    /** Divisórias e linha do tempo (decorativo). */
    val divider: Color,
    /** Papel quadriculado do gráfico. */
    val gridLine: Color,
    /** Eixos do gráfico. */
    val axisLine: Color,
)
