package com.br.persistentcalculator.feature.graph.domain.model

/**
 * Polilinha contínua em coordenadas do **mundo** (spec 10, R3.1): `xs` crescente, mesmo tamanho de `ys`, ao menos 2 pontos.
 * Arrays primitivos, e não `List<PlotPoint>`, porque são milhares de pontos por quadro.
 */
class PlotSegment(val xs: DoubleArray, val ys: DoubleArray) {
    init {
        require(xs.size == ys.size) { "xs (${xs.size}) e ys (${ys.size}) com tamanhos diferentes" }
        require(xs.size >= 2) { "Segmento precisa de ao menos 2 pontos" }
    }

    val size: Int get() = xs.size
}
