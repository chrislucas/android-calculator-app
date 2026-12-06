package com.br.persistentcalculator.feature.graph.domain.model

/**
 * Pontos notáveis do intervalo visível (spec 12, R1.1): raízes e extremos de cada função ([pointsByFunction], por id e
 * ordenados por `x`) e interseções de cada par ([intersections], com os dois ids em `functionIds`). Funções em
 * [truncatedFunctionIds] tinham mais pontos que o teto e mostram só os primeiros (R1.6).
 */
data class FunctionAnalysis(
    val pointsByFunction: Map<String, List<CriticalPoint>>,
    val intersections: List<CriticalPoint>,
    val truncatedFunctionIds: Set<String>,
) {
    companion object {
        val EMPTY = FunctionAnalysis(emptyMap(), emptyList(), emptySet())
    }
}
