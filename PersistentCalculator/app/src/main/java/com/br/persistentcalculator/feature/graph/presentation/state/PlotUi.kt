package com.br.persistentcalculator.feature.graph.presentation.state

import com.br.persistentcalculator.feature.graph.domain.model.AxisScale
import com.br.persistentcalculator.feature.graph.domain.model.PlotSegment

/** Curva amostrada em coordenadas do mundo; a tela mapeia com o viewport atual. */
data class PlotUi(val functionId: String, val colorIndex: Int, val revision: Int, val segments: List<PlotSegment>)

/** Marcas dos dois eixos para o viewport atual. */
data class AxisUi(val x: AxisScale, val y: AxisScale) {
    companion object {
        val EMPTY = AxisUi(AxisScale.EMPTY, AxisScale.EMPTY)
    }
}
