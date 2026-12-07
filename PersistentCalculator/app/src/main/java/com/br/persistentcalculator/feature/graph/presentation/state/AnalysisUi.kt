package com.br.persistentcalculator.feature.graph.presentation.state

import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import kotlin.math.abs

/**
 * Ponto notável na tela (spec 12, R1). [colorIndexes] são as funções do ponto (uma; duas na interseção): dão a cor do
 * marcador e os rótulos `fₙ` ([labelNumbers]).
 */
data class CriticalPointUi(val type: CriticalPointType, val x: Double, val y: Double, val colorIndexes: List<Int>) {
    val labelNumbers: List<Int> get() = colorIndexes.map { it + 1 }
}

/** Pontos de uma função, ordenados por `x`. [isTruncated]: havia mais de 50 (R1.6). */
data class FunctionPointsUi(val functionId: String, val colorIndex: Int, val points: List<CriticalPointUi>, val isTruncated: Boolean) {
    val labelNumber: Int get() = colorIndex + 1
}

/** Análise das funções que estão na tela agora; a lista de pontos agrupa por função e deixa as interseções por último. */
data class AnalysisUi(val functions: List<FunctionPointsUi>, val intersections: List<CriticalPointUi>) {
    val allPoints: List<CriticalPointUi> get() = functions.flatMap { it.points } + intersections

    /**
     * O mesmo [point] nesta análise: ele próprio ou, recalculado com outro viewport (os últimos algarismos mudam), o ponto
     * do mesmo tipo e das mesmas funções mais perto dele, a até [tolerance] em `x`. Assim o cartão acompanha o ponto quando
     * o gráfico anda e a análise é refeita.
     */
    fun pointMatching(point: CriticalPointUi, tolerance: Double): CriticalPointUi? = allPoints.firstOrNull { it == point } ?: allPoints
        .filter { it.type == point.type && it.colorIndexes == point.colorIndexes && abs(it.x - point.x) <= tolerance }
        .minByOrNull { abs(it.x - point.x) }
}
