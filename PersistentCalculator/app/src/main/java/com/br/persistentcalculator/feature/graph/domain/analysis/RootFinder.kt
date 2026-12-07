package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign

/**
 * Raízes de `f` em `[xMin, xMax]` (spec 10, R5.2 e R5.4).
 *
 * 1. Amostra `samples` intervalos ([SampleGrid]); zero exato num ponto da grade já é raiz.
 * 2. Cada troca de sinal entre vizinhos é refinada por **Newton com salvaguarda** ([refine]).
 * 3. Raiz cujo |f| refinado passa de 1e-6 × escala é falsa: era um polo (`1/x`, assíntotas de `tan`) e é descartada.
 * 4. **Raiz dupla** (tangente ao eixo, sem troca de sinal, como `x²` em 0): mínimo local de |f| na grade, refinado pela
 *    seção áurea, vale como raiz se |f| < 1e-9 × escala.
 * 5. Ordena, junta as que distam menos de 1e-9 relativo e devolve no máximo 50.
 *
 * Só raízes **isoladas**: `f` zero em todos os pontos definidos (`f ≡ 0`, ou `f − g` de funções iguais) não tem raiz a marcar.
 */
class RootFinder {
    fun find(function: RealFunction, xMin: Double, xMax: Double, samples: Int): List<CriticalPoint> {
        val grid = SampleGrid.of(function, xMin, xMax, samples)
        if (grid == null || grid.isIdenticallyZero) return emptyList()
        val candidates = exactZeros(grid) + signChangeRoots(function, grid) + doubleRoots(function, grid)
        return deduplicate(candidates.sorted()).take(MAX_RESULTS).map { CriticalPoint(CriticalPointType.ROOT, it, function(it)) }
    }

    private fun exactZeros(grid: SampleGrid): List<Double> = (0..grid.lastIndex).filter { grid.ys[it] == 0.0 }.map { grid.xs[it] }

    private fun signChangeRoots(function: RealFunction, grid: SampleGrid): List<Double> = (0 until grid.lastIndex)
        .filter { hasSignChange(grid.ys[it], grid.ys[it + 1]) }
        .map { refine(function, grid.xs[it], grid.xs[it + 1]) }
        .filter { abs(function(it)) <= FALSE_ROOT_TOLERANCE * grid.scale }

    private fun doubleRoots(function: RealFunction, grid: SampleGrid): List<Double> {
        val magnitude: RealFunction = { abs(function(it)) }
        return (1 until grid.lastIndex)
            .filter { isTouchingCandidate(grid.ys[it - 1], grid.ys[it], grid.ys[it + 1]) }
            .map { GoldenSectionSearch.minimize(magnitude, grid.xs[it - 1], grid.xs[it + 1]) }
            .filter { abs(function(it)) < DOUBLE_ROOT_TOLERANCE * grid.scale }
    }

    /** Mínimo local estrito de |f| sem troca de sinal nem zero exato (já tratados pelos outros caminhos). */
    private fun isTouchingCandidate(left: Double, middle: Double, right: Double): Boolean =
        left.isFinite() && middle.isFinite() && right.isFinite() && middle != 0.0 &&
            left.sign == middle.sign && middle.sign == right.sign &&
            abs(middle) < abs(left) && abs(middle) <= abs(right)

    private fun hasSignChange(left: Double, right: Double): Boolean =
        left.isFinite() && right.isFinite() && left != 0.0 && right != 0.0 && left.sign != right.sign

    /**
     * Newton com salvaguarda em `[a, b]`, com `f(a)·f(b) < 0`: o passo de Newton (derivada numérica) só é aceito se ficar
     * dentro do intervalo e reduzir |f|; senão, bissecção. O intervalo sempre guarda a troca de sinal e nunca cresce, e perto
     * de uma raiz simples a convergência é quadrática. Não há garantia de que ele caia à metade a cada passo: um passo de
     * Newton aceito pode encolhê-lo pouco (o `rtsafe` do Numerical Recipes exige isso). O término vem do teto de
     * [MAX_ITERATIONS] iterações.
     */
    private fun refine(function: RealFunction, start: Double, end: Double): Double {
        var a = start
        var b = end
        val signAtA = function(a).sign
        var x = (a + b) / 2
        var converged = false
        var iterations = 0
        while (!converged && iterations < MAX_ITERATIONS) {
            val fx = function(x)
            if (fx == 0.0) {
                converged = true
            } else {
                if (fx.sign == signAtA) a = x else b = x
                val candidate = newtonStepOrBisection(function, x, fx, a, b)
                converged = abs(candidate - x) < CONVERGENCE * max(1.0, abs(x))
                x = candidate
            }
            iterations++
        }
        return x
    }

    private fun newtonStepOrBisection(function: RealFunction, x: Double, fx: Double, a: Double, b: Double): Double {
        val newton = x - fx / NumericDerivative.at(function, x)
        val accepted = newton.isFinite() && newton > a && newton < b && abs(function(newton)) <= abs(fx)
        return if (accepted) newton else (a + b) / 2
    }

    private fun deduplicate(sorted: List<Double>): List<Double> = sorted.fold(mutableListOf()) { kept, x ->
        val previous = kept.lastOrNull()
        if (previous == null || abs(x - previous) > DUPLICATE_TOLERANCE * max(1.0, abs(x))) kept += x
        kept
    }

    private companion object {
        const val MAX_ITERATIONS = 100
        const val CONVERGENCE = 1e-12
        const val FALSE_ROOT_TOLERANCE = 1e-6
        const val DOUBLE_ROOT_TOLERANCE = 1e-9
        const val DUPLICATE_TOLERANCE = 1e-9
        const val MAX_RESULTS = 50
    }
}
