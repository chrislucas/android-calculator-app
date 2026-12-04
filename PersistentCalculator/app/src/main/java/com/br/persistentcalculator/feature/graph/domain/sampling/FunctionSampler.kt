package com.br.persistentcalculator.feature.graph.domain.sampling

import com.br.persistentcalculator.feature.graph.domain.model.PlotSegment
import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import kotlin.math.abs

/**
 * Transforma `f(x)` em polilinhas desenháveis (spec 10, R3).
 *
 * 1. Um ponto por coluna de pixel (`widthPx + 1` pontos, das bordas inclusive).
 * 2. Entre dois vizinhos:
 *    - os dois indefinidos → nada (o segmento já está fechado);
 *    - só um definido → borda do domínio: bissecta até 6 níveis para chegar perto dela (`sqrt(x)` perto de 0);
 *    - os dois fora da tela do mesmo lado → liga sem refinar (o trecho é invisível);
 *    - [DiscontinuityDetector] acusa quebra → bissecta para localizar e, no último nível, fecha o segmento;
 *    - salto na tela maior que 2 px → bissecta (até 6 níveis);
 *    - salto que sobrou maior que a altura do viewport → fecha o segmento: um degrau ou uma assíntota nunca vira linha
 *      vertical;
 *    - senão → liga.
 * 3. No máximo `8 × widthPx` pontos por função: esgotado o orçamento, não bissecta mais.
 *
 * Os `y` saem limitados a `yMin − 10·altura` … `yMax + 10·altura`, para o desenho em `Float` não estourar.
 */
class FunctionSampler(private val discontinuityDetector: DiscontinuityDetector) {
    fun sample(function: RealFunction, viewport: Viewport, widthPx: Int, heightPx: Int): List<PlotSegment> {
        if (widthPx <= 0 || heightPx <= 0) return emptyList()
        return SamplingPass(function, viewport, widthPx, heightPx).run()
    }

    private inner class SamplingPass(
        private val function: RealFunction,
        private val viewport: Viewport,
        private val widthPx: Int,
        heightPx: Int,
    ) {
        private val segments = mutableListOf<PlotSegment>()
        private val current = SegmentBuilder()
        private var refinementBudget = MAX_POINTS_PER_PIXEL * widthPx - (widthPx + 1)
        private val worldPerPixelY = viewport.height / heightPx
        private val lowestY = viewport.yMin - CLAMP_SCREENS * viewport.height
        private val highestY = viewport.yMax + CLAMP_SCREENS * viewport.height

        fun run(): List<PlotSegment> {
            val step = viewport.width / widthPx
            var x0 = viewport.xMin
            var y0 = function(x0)
            if (y0.isFinite()) current.add(x0, clamp(y0))
            for (column in 1..widthPx) {
                val x1 = if (column == widthPx) viewport.xMax else viewport.xMin + column * step
                val y1 = function(x1)
                connect(x0, y0, x1, y1, depth = 0)
                x0 = x1
                y0 = y1
            }
            current.drainTo(segments)
            return segments
        }

        /** Invariante: se `y0` é finito, o segmento atual termina em `(x0, y0)`; senão, está fechado. */
        private fun connect(x0: Double, y0: Double, x1: Double, y1: Double, depth: Int) {
            val defined0 = y0.isFinite()
            val defined1 = y1.isFinite()
            when {
                !defined0 && !defined1 -> Unit

                defined0 != defined1 -> if (canRefine(depth)) bisect(x0, y0, x1, y1, depth) else domainEdge(defined0, x1, y1)

                isOffScreenOnSameSide(y0, y1) -> current.add(x1, clamp(y1))

                discontinuityDetector.isBreak(x0, y0, x1, y1, function, viewport) ->
                    if (canRefine(depth)) bisect(x0, y0, x1, y1, depth) else breakBefore(x1, y1)

                abs(y1 - y0) > REFINE_ABOVE_PX * worldPerPixelY && canRefine(depth) -> bisect(x0, y0, x1, y1, depth)

                abs(y1 - y0) > viewport.height -> breakBefore(x1, y1)

                else -> current.add(x1, clamp(y1))
            }
        }

        private fun bisect(x0: Double, y0: Double, x1: Double, y1: Double, depth: Int) {
            val xm = (x0 + x1) / 2
            val ym = function(xm)
            refinementBudget--
            connect(x0, y0, xm, ym, depth + 1)
            connect(xm, ym, x1, y1, depth + 1)
        }

        private fun domainEdge(leftDefined: Boolean, x1: Double, y1: Double) {
            if (leftDefined) current.drainTo(segments) else current.add(x1, clamp(y1))
        }

        private fun breakBefore(x1: Double, y1: Double) {
            current.drainTo(segments)
            current.add(x1, clamp(y1))
        }

        private fun canRefine(depth: Int) = depth < MAX_DEPTH && refinementBudget > 0

        private fun isOffScreenOnSameSide(y0: Double, y1: Double) =
            (y0 > viewport.yMax && y1 > viewport.yMax) || (y0 < viewport.yMin && y1 < viewport.yMin)

        private fun clamp(y: Double) = y.coerceIn(lowestY, highestY)
    }

    /** Polilinha em construção; [drainTo] publica se tiver 2+ pontos (um ponto solto não se desenha) e recomeça. */
    private class SegmentBuilder {
        private var xs = DoubleArray(INITIAL_CAPACITY)
        private var ys = DoubleArray(INITIAL_CAPACITY)
        private var size = 0

        fun add(x: Double, y: Double) {
            if (size == xs.size) {
                xs = xs.copyOf(size * 2)
                ys = ys.copyOf(size * 2)
            }
            xs[size] = x
            ys[size] = y
            size++
        }

        fun drainTo(segments: MutableList<PlotSegment>) {
            if (size >= 2) segments += PlotSegment(xs.copyOf(size), ys.copyOf(size))
            size = 0
        }
    }

    private companion object {
        const val MAX_DEPTH = 6
        const val MAX_POINTS_PER_PIXEL = 8
        const val REFINE_ABOVE_PX = 2.0
        const val CLAMP_SCREENS = 10.0
        const val INITIAL_CAPACITY = 256
    }
}
