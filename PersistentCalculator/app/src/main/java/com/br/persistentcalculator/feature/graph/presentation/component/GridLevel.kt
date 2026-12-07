package com.br.persistentcalculator.feature.graph.presentation.component

import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.pow

/** Um nível do papel quadriculado: linhas a cada [step] unidades do mundo, com [alpha] de 0 a 1. */
internal data class GridLevel(val step: Double, val alpha: Float)

/**
 * Papel quadriculado com zoom contínuo (como os quadros infinitos): há uma família de linhas a cada `10ᵏ` unidades, e a
 * opacidade de cada uma depende só do espaço entre as linhas na tela. Abaixo de [fadeStartPx] o nível some; ele aparece
 * aos poucos até [fadeEndPx] e daí fica inteiro. Ao aproximar, um nível mais fino surge entre as linhas sem saltos; ao
 * afastar, ele se apaga. As linhas de um nível mais grosso coincidem com as do mais fino e saem por cima, mais escuras.
 *
 * Os níveis grossos também se apagam, entre metade e todo o tamanho do eixo ([extentPx]): sem isso, o nível mais grosso
 * sumiria de uma vez ao deixar de caber, e as linhas dele passariam de escuras a claras num quadro. Assim, a intensidade
 * de qualquer linha varia de forma contínua com o zoom. Uma linha que pertence a vários níveis é desenhada uma vez por
 * nível, uma sobre a outra: a opacidade final é `1 − Π(1 − αᵢ)` (composição "over", não soma), contínua em cada `αᵢ`.
 */
internal fun gridLevels(pxPerUnit: Double, extentPx: Float, fadeStartPx: Float, fadeEndPx: Float): List<GridLevel> {
    if (!pxPerUnit.isFinite() || pxPerUnit <= 0.0 || extentPx <= 0f) return emptyList()
    val firstExponent = ceil(log10(fadeStartPx / pxPerUnit)).toInt()
    return generateSequence(firstExponent) { it + 1 }
        .map { exponent -> GridLevelDefaults.TEN.pow(exponent) }
        .takeWhile { step -> step * pxPerUnit < extentPx }
        .map { step ->
            val spacing = (step * pxPerUnit).toFloat()
            val fadeIn = ((spacing - fadeStartPx) / (fadeEndPx - fadeStartPx)).coerceIn(0f, 1f)
            val fadeOut = ((extentPx - spacing) / (extentPx / 2)).coerceIn(0f, 1f)
            GridLevel(step, fadeIn * fadeOut)
        }
        .filter { it.alpha > 0f }
        .toList()
}

private object GridLevelDefaults {
    const val TEN = 10.0
}
