package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/** Cores e medidas da grade e dos eixos, em pixels já convertidos pelo chamador. */
internal data class AxisStyle(
    val gridColor: Color,
    val axisColor: Color,
    val labelStyle: TextStyle,
    val lineWidthPx: Float,
    val labelPaddingPx: Float,
)
