package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/**
 * Cores e medidas da grade e dos eixos, em pixels já convertidos pelo chamador. Um nível da grade começa a aparecer com as
 * linhas a [gridFadeStartPx] umas das outras e fica inteiro a partir de [gridFadeEndPx] (veja [gridLevels]).
 */
internal data class AxisStyle(
    val gridColor: Color,
    val axisColor: Color,
    val labelStyle: TextStyle,
    val lineWidthPx: Float,
    val labelPaddingPx: Float,
    val gridFadeStartPx: Float,
    val gridFadeEndPx: Float,
)
