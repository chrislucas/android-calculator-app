package com.br.persistentcalculator.feature.graph.domain.axis

import com.br.persistentcalculator.feature.graph.domain.model.AxisScale
import com.br.persistentcalculator.feature.graph.domain.model.AxisTick
import java.math.BigDecimal
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/**
 * Marcas "bonitas" de um eixo (spec 10, R4): passo 1, 2 ou 5 × 10ᵏ, o menor que gera no máximo `targetCount + 1` marcas.
 * As marcas são múltiplos inteiros do passo, então o 0 entra sempre que estiver no intervalo.
 *
 * Os valores são calculados em [BigDecimal] (múltiplo exato do passo decimal), para o rótulo nunca sair
 * `0.30000000000000004`. O eixo usa notação científica se algum rótulo ficaria fora de `[1e-4, 1e6)`: como toda marca
 * não nula é múltiplo do passo, basta olhar o passo e a maior marca.
 */
object AxisTicks {
    private const val DEFAULT_TARGET_COUNT = 8
    private const val SCIENTIFIC_BELOW = 1e-4
    private const val SCIENTIFIC_FROM = 1e6
    private const val BOUNDARY_TOLERANCE = 1e-9
    private const val TEN = 10.0
    private const val ZERO = "0"
    private val NICE_MANTISSAS = intArrayOf(1, 2, 5, 10)

    fun compute(min: Double, max: Double, targetCount: Int = DEFAULT_TARGET_COUNT): AxisScale {
        if (!min.isFinite() || !max.isFinite() || max <= min) return AxisScale.EMPTY
        val step = niceStep((max - min) / targetCount.coerceAtLeast(1))
        val stepAsDouble = step.toDouble()
        val first = ceil(min / stepAsDouble - BOUNDARY_TOLERANCE).toLong()
        val last = floor(max / stepAsDouble + BOUNDARY_TOLERANCE).toLong()
        val values = (first..last).map { step.multiply(BigDecimal.valueOf(it)) }
        val largest = values.maxOf { it.abs() }.toDouble()
        val isScientific = stepAsDouble < SCIENTIFIC_BELOW || largest >= SCIENTIFIC_FROM
        val decimals = step.stripTrailingZeros().scale().coerceAtLeast(0)
        val ticks = values.map { AxisTick(it.toDouble(), if (isScientific) scientific(it) else plain(it, decimals)) }
        return AxisScale(stepAsDouble, decimals, isScientific, ticks)
    }

    /** Menor `m × 10ᵏ` (m em 1, 2, 5, 10) maior ou igual a [rawStep], como decimal exato. */
    private fun niceStep(rawStep: Double): BigDecimal {
        val exponent = floor(log10(rawStep)).toInt()
        val normalized = rawStep / TEN.pow(exponent)
        val mantissa = NICE_MANTISSAS.first { it >= normalized - BOUNDARY_TOLERANCE }
        return BigDecimal.valueOf(mantissa.toLong()).scaleByPowerOfTen(exponent)
    }

    private fun plain(value: BigDecimal, decimals: Int): String =
        if (value.signum() == 0) ZERO else value.setScale(decimals).toPlainString()

    private fun scientific(value: BigDecimal): String {
        if (value.signum() == 0) return ZERO
        val stripped = value.stripTrailingZeros()
        val exponent = stripped.precision() - stripped.scale() - 1
        return "${stripped.movePointLeft(exponent).toPlainString()}E$exponent"
    }
}
