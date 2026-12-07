package com.br.persistentcalculator.feature.graph.domain.sampling

import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Decide se dois pontos vizinhos estão separados por uma assíntota ou um salto (spec 10, R3.3).
 *
 * Só olha pares cujo salto vertical passa da altura do viewport (o resto é curva comum). Nesses, avalia o ponto médio:
 * - indefinido (`NaN`/±∞) → quebra (`1/x` com o meio em 0);
 * - fora de `[min(y0, y1), max(y0, y1)]` alargado em 10% → quebra: uma curva contínua passaria entre os vizinhos, uma
 *   assíntota "foge" (`tan(x)` perto de π/2);
 * - sinais opostos e |meio| maior que os dois vizinhos → quebra.
 *
 * Um degrau cujo meio cai num dos lados (`abs(x)/x`) passa por aqui como contínuo: o [FunctionSampler] resolve
 * bissectando até a profundidade máxima e quebrando o salto que sobrar.
 */
class DiscontinuityDetector {
    fun isBreak(x0: Double, y0: Double, x1: Double, y1: Double, function: RealFunction, viewport: Viewport): Boolean =
        abs(y1 - y0) > viewport.height && isMiddleOutOfPlace(y0, function((x0 + x1) / 2), y1)

    private fun isMiddleOutOfPlace(y0: Double, middle: Double, y1: Double): Boolean {
        if (!middle.isFinite()) return true
        val low = min(y0, y1)
        val high = max(y0, y1)
        val margin = (high - low) * MIDPOINT_TOLERANCE
        val escapes = middle < low - margin || middle > high + margin
        val blowsUpBetweenSigns = y0 * y1 < 0.0 && abs(middle) > max(abs(y0), abs(y1))
        return escapes || blowsUpBetweenSigns
    }

    private companion object {
        const val MIDPOINT_TOLERANCE = 0.1
    }
}
