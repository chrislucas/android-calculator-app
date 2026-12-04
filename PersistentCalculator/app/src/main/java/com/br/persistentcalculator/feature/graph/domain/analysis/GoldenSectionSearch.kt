package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Busca da seção áurea: mínimo de uma função unimodal em `[a, b]`, sem derivada. Cada passo descarta 38,2% do intervalo
 * reaproveitando um dos dois pontos internos (uma avaliação por passo). Para com largura ≤ 1e-10 relativa.
 * `NaN` perde toda comparação, então o lado indefinido é descartado.
 */
internal object GoldenSectionSearch {
    private val INVERSE_PHI = (sqrt(5.0) - 1) / 2
    private const val RELATIVE_TOLERANCE = 1e-10
    private const val MAX_ITERATIONS = 200

    fun minimize(function: RealFunction, start: Double, end: Double): Double {
        var a = start
        var b = end
        var c = b - INVERSE_PHI * (b - a)
        var d = a + INVERSE_PHI * (b - a)
        var fc = function(c)
        var fd = function(d)
        var iterations = 0
        while (b - a > RELATIVE_TOLERANCE * max(1.0, max(abs(a), abs(b))) && iterations < MAX_ITERATIONS) {
            if (fc < fd) {
                b = d
                d = c
                fd = fc
                c = b - INVERSE_PHI * (b - a)
                fc = function(c)
            } else {
                a = c
                c = d
                fc = fd
                d = a + INVERSE_PHI * (b - a)
                fd = function(d)
            }
            iterations++
        }
        return (a + b) / 2
    }
}
