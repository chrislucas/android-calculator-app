package com.br.persistentcalculator.feature.graph.domain.analysis

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

/**
 * `x` de um ponto achado por busca, sem os algarismos que o `Double` não sustenta (spec 12, R1.4). A seção áurea para com
 * largura 1e-10 e, perto de um extremo, `f` é plana em `Double` (em `x² − 4`, `f(x)` é exatamente −4 para |x| ≤ 1,49e-8, onde
 * x² fica abaixo de meio ulp de 4): o cartão mostraria `x = −4,37E−11` no lugar de 0, ou `1,57079633971` no máximo de
 * `sin`, errado da 8ª casa decimal em diante.
 *
 * Devolve o primeiro candidato, a até `maxShift` de `x`, que `isAsGood` aceita: 0, depois `x` com 1, 2… 17 algarismos
 * significativos. Com 17 algarismos o candidato é o próprio `x`, que sempre se aceita.
 */
internal object ShortestDecimal {
    private const val MAX_DIGITS = 17

    fun near(x: Double, maxShift: Double, isAsGood: (Double) -> Boolean): Double {
        if (!x.isFinite()) return x
        val rounded = (1..MAX_DIGITS).asSequence().map { BigDecimal(x).round(MathContext(it, RoundingMode.HALF_EVEN)).toDouble() }
        return (sequenceOf(0.0) + rounded).firstOrNull { abs(it - x) <= maxShift && isAsGood(it) } ?: x
    }
}
