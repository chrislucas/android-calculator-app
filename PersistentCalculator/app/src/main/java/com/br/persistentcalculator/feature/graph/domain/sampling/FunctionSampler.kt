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
 *    - no 6º nível, salto que sobrou maior que 2 px e com pelo menos metade do salto da coluna → [isUnresolvedStep];
 *      degrau → fecha o segmento;
 *    - salto que sobrou maior que a altura do viewport → fecha o segmento: um degrau ou uma assíntota nunca vira linha
 *      vertical;
 *    - senão → liga.
 * 3. No máximo `8 × widthPx` pontos por função. Cada coluna tem uma cota de [COLUMN_SHARE] bissecções; a que ela não usa
 *    vai para um fundo comum, que começa com `widthPx − 1` e cobre as colunas que precisam de mais (assíntotas). Esgotados
 *    cota e fundo, não bissecta mais. Com um orçamento só, gasto da esquerda para a direita, uma oscilação à esquerda
 *    deixava a direita só com a grade (`sin(1/x)` em [−1, 1]: 2207 pontos à esquerda de 0 e 192 à direita).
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
        private val budget = RefinementBudget(widthPx)
        private var columnJump = 0.0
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
                budget.startColumn()
                columnJump = abs(y1 - y0)
                connect(x0, y0, x1, y1, depth = 0)
                budget.endColumn()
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

                isLeftoverStep(x0, y0, x1, y1, depth) -> breakBefore(x1, y1)

                abs(y1 - y0) > viewport.height -> breakBefore(x1, y1)

                else -> current.add(x1, clamp(y1))
            }
        }

        private fun bisect(x0: Double, y0: Double, x1: Double, y1: Double, depth: Int) {
            val xm = (x0 + x1) / 2
            val ym = function(xm)
            budget.spend()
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

        private fun canRefine(depth: Int) = depth < MAX_DEPTH && budget.isAvailable()

        /**
         * Salto que sobrou no último nível e concentra pelo menos metade do salto da coluna: candidato a degrau. Num trecho
         * íngreme contínuo (`tan` perto da assíntota), o salto se espalha pelas folhas e quase nenhuma passa deste filtro.
         */
        private fun isLeftoverStep(x0: Double, y0: Double, x1: Double, y1: Double, depth: Int): Boolean {
            val jump = abs(y1 - y0)
            return depth >= MAX_DEPTH && jump > REFINE_ABOVE_PX * worldPerPixelY && jump >= STEP_REMAINING_FRACTION * columnJump &&
                isUnresolvedStep(x0, y0, x1, y1)
        }

        /**
         * Até [STEP_PROBES] bissecções a mais, sempre na metade de maior salto, gastas do orçamento. Num degrau o salto não
         * diminui (fica inteiro numa metade); numa função contínua, encolhe com o intervalo (metade por passo numa reta, ~2/3
         * perto de uma assíntota de `tan`, 2^(−1/3) em `x^(1/3)`). Degrau: sobrou mais que [STEP_REMAINING_FRACTION] do salto.
         * Sem orçamento, não decide (a regra da altura do viewport continua valendo).
         */
        private fun isUnresolvedStep(x0: Double, y0: Double, x1: Double, y1: Double): Boolean {
            var left = x0
            var leftY = y0
            var right = x1
            var rightY = y1
            for (probe in 1..STEP_PROBES) {
                val middle = (left + right) / 2
                if (!budget.isAvailable() || middle <= left || middle >= right) break
                val middleY = function(middle)
                budget.spend()
                if (!middleY.isFinite()) return true
                if (abs(middleY - leftY) >= abs(rightY - middleY)) {
                    right = middle
                    rightY = middleY
                } else {
                    left = middle
                    leftY = middleY
                }
            }
            return abs(rightY - leftY) > STEP_REMAINING_FRACTION * abs(y1 - y0)
        }

        private fun isOffScreenOnSameSide(y0: Double, y1: Double) =
            (y0 > viewport.yMax && y1 > viewport.yMax) || (y0 < viewport.yMin && y1 < viewport.yMin)

        private fun clamp(y: Double) = y.coerceIn(lowestY, highestY)
    }

    /** Bissecções de uma passada: [COLUMN_SHARE] por coluna e um fundo comum com o que as colunas não usam. */
    private class RefinementBudget(widthPx: Int) {
        private var shared = (MAX_POINTS_PER_PIXEL - COLUMN_SHARE) * widthPx - (widthPx + 1)
        private var column = 0

        fun startColumn() {
            column = COLUMN_SHARE
        }

        fun endColumn() {
            shared += column
            column = 0
        }

        fun isAvailable() = column > 0 || shared > 0

        fun spend() {
            if (column > 0) column-- else shared--
        }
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

        /** Bissecções garantidas a cada coluna; das 7 por coluna que cabem no teto, 1 vai para o fundo comum. */
        const val COLUMN_SHARE = 6
        const val STEP_PROBES = 12
        const val STEP_REMAINING_FRACTION = 0.5
        const val REFINE_ABOVE_PX = 2.0
        const val CLAMP_SCREENS = 10.0
        const val INITIAL_CAPACITY = 256
    }
}
