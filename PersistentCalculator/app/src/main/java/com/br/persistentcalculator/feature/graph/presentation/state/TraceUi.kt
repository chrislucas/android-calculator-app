package com.br.persistentcalculator.feature.graph.presentation.state

/** Cursor de leitura (R4.3): o `x` do dedo e o valor de cada função visível nele. */
data class TraceUi(val x: Double, val values: List<TraceValueUi>)

/** [y] é `NaN` (ou infinito) quando a função não está definida em `x`; a tela mostra "indefinido". */
data class TraceValueUi(val functionId: String, val colorIndex: Int, val y: Double) {
    val labelNumber: Int get() = colorIndex + 1
}
