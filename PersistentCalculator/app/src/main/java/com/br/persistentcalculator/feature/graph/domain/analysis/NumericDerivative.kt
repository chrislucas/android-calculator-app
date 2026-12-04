package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.ulp

/**
 * Derivada por diferença central (spec 10, R5.1): `(f(x+h) − f(x−h)) / 2h` com `h = ∛ε · max(1, |x|)`.
 *
 * `∛ε` equilibra o erro de truncamento (∝ h²) com o de arredondamento (∝ ε/h). O `h` é reajustado para `(x + h) − x`, um
 * passo que o `Double` representa exatamente, senão o denominador mentiria. Função indefinida perto de `x` dá `NaN`.
 */
object NumericDerivative {
    private val CBRT_EPSILON = cbrt(1.0.ulp)

    fun at(function: RealFunction, x: Double): Double {
        val step = (x + CBRT_EPSILON * max(1.0, abs(x))) - x
        return (function(x + step) - function(x - step)) / (2 * step)
    }
}
