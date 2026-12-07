package com.br.persistentcalculator.feature.graph.domain.model

import kotlin.math.abs

/**
 * Janela do mundo visível no gráfico (spec 10, R2). Invariante: limites finitos, `xMax > xMin` e `yMax > yMin`.
 *
 * [pan], [zoom] e [zoomAxes] nunca lançam: entrada inválida (fator ≤ 0, `NaN`, ∞) devolve o próprio viewport, e o
 * resultado é limitado. A largura e a altura ficam entre [MIN_SPAN] e [MAX_SPAN]; perto de coordenadas grandes, a largura
 * mínima cresce para [RELATIVE_MIN_SPAN] × |centro|, porque abaixo disso o `Double` não distingue `xMin` de `xMax`. Pelo
 * mesmo motivo o centro fica em ±[MAX_CENTER].
 */
data class Viewport(val xMin: Double, val xMax: Double, val yMin: Double, val yMax: Double) {
    init {
        require(xMin.isFinite() && xMax.isFinite() && yMin.isFinite() && yMax.isFinite()) { "Viewport não finito: $this" }
        require(xMax > xMin && yMax > yMin) { "Viewport vazio ou invertido: $this" }
    }

    val width: Double get() = xMax - xMin
    val height: Double get() = yMax - yMin

    /** Desloca em unidades do mundo (o gesto converte os pixels com o `ScreenMapper`). */
    fun pan(deltaX: Double, deltaY: Double): Viewport {
        if (!deltaX.isFinite() || !deltaY.isFinite()) return this
        val x = Axis.centered((xMin + xMax) / 2 + deltaX, width)
        val y = Axis.centered((yMin + yMax) / 2 + deltaY, height)
        return Viewport(x.min, x.max, y.min, y.max)
    }

    /** [factor] > 1 aproxima, < 1 afasta. O ponto ([focusX], [focusY]) continua no mesmo pixel. */
    fun zoom(factor: Double, focusX: Double, focusY: Double): Viewport = zoomAxes(factor, factor, focusX, focusY)

    /** Pinça anisotrópica: um fator por eixo, mesmo ponto de foco fixo. */
    fun zoomAxes(factorX: Double, factorY: Double, focusX: Double, focusY: Double): Viewport {
        val valid = listOf(factorX, factorY).all { it.isFinite() && it > 0.0 } && focusX.isFinite() && focusY.isFinite()
        if (!valid) return this
        val x = Axis.zoomed(xMin, xMax, factorX, focusX)
        val y = Axis.zoomed(yMin, yMax, factorY, focusY)
        return Viewport(x.min, x.max, y.min, y.max)
    }

    /**
     * Acrescenta em cada lado [fraction] da largura e da altura (spec 11: amostrar com margem para o arraste curto não
     * mostrar borda vazia). Fração ≤ 0 ou não finita devolve o próprio viewport.
     */
    fun expandedBy(fraction: Double): Viewport {
        if (!fraction.isFinite() || fraction <= 0.0) return this
        val scale = 1 + 2 * fraction
        val x = Axis.centered((xMin + xMax) / 2, width * scale)
        val y = Axis.centered((yMin + yMax) / 2, height * scale)
        return Viewport(x.min, x.max, y.min, y.max)
    }

    /** Um eixo já limitado; a única forma de construir limites a partir de centro e largura. */
    private class Axis private constructor(val min: Double, val max: Double) {
        companion object {
            fun centered(center: Double, span: Double): Axis {
                val clampedCenter = center.coerceIn(-MAX_CENTER, MAX_CENTER)
                val clampedSpan = clampSpan(span, clampedCenter)
                return Axis(clampedCenter - clampedSpan / 2, clampedCenter + clampedSpan / 2)
            }

            fun zoomed(min: Double, max: Double, factor: Double, focus: Double): Axis {
                val fraction = (focus - min) / (max - min)
                val span = clampSpan((max - min) / factor, focus)
                val newMin = focus - fraction * span
                return centered(newMin + span / 2, span)
            }

            private fun clampSpan(span: Double, center: Double): Double =
                span.coerceIn(maxOf(MIN_SPAN, abs(center.coerceIn(-MAX_CENTER, MAX_CENTER)) * RELATIVE_MIN_SPAN), MAX_SPAN)
        }
    }

    companion object {
        const val MIN_SPAN = 1e-9
        const val MAX_SPAN = 1e9
        const val RELATIVE_MIN_SPAN = 1e-11
        const val MAX_CENTER = 1e12
        private const val STANDARD_HALF_WIDTH = 10.0

        /** `x ∈ [−10, 10]` e `y` centrado em 0 com unidades quadradas; [aspectRatio] = altura/largura da tela. */
        fun standard(aspectRatio: Double): Viewport {
            val ratio = aspectRatio.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
            val halfHeight = (STANDARD_HALF_WIDTH * ratio).coerceIn(MIN_SPAN / 2, MAX_SPAN / 2)
            return Viewport(-STANDARD_HALF_WIDTH, STANDARD_HALF_WIDTH, -halfHeight, halfHeight)
        }
    }
}
