package com.br.persistentcalculator.feature.graph.domain.model

/** Marca de eixo: [value] para posicionar e [label] canônico (ponto decimal, `-` ASCII, `2E6`), que a UI localiza. */
data class AxisTick(val value: Double, val label: String)

/**
 * Marcas de um eixo (spec 10, R4). [step] é 1, 2 ou 5 × 10ᵏ. [decimals] são as casas dos rótulos comuns. Com
 * [isScientific], todos os rótulos do eixo vão em notação científica (mantissa sem zeros à direita), para o eixo não
 * misturar `500000` com `1E6`.
 */
data class AxisScale(val step: Double, val decimals: Int, val isScientific: Boolean, val ticks: List<AxisTick>) {
    companion object {
        val EMPTY = AxisScale(step = 0.0, decimals = 0, isScientific = false, ticks = emptyList())
    }
}
