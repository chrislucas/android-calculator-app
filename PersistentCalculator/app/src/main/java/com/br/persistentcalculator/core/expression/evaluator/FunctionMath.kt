package com.br.persistentcalculator.core.expression.evaluator

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.MathFunction
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Funções em `Double`, compartilhadas pelos dois avaliadores para que a semântica seja idêntica.
 * Fora do domínio o resultado é `NaN` (o avaliador decimal o transforma em `DomainError`).
 */
internal object FunctionMath {
    /** Abaixo disto o resultado trigonométrico é ruído de ponto flutuante (`sin(π)`)... */
    private const val TRIG_ZERO_SNAP = 1e-14

    /** ...desde que o argumento não seja ele mesmo minúsculo (`sin(1E-8)` é legítimo). */
    private const val TRIG_MIN_ARGUMENT = 1e-7

    /** `|cos(x)|` abaixo disto em radianos: `tan` está na assíntota. */
    private const val TAN_ASYMPTOTE = 1e-12
    private const val RIGHT_ANGLE = 90.0
    private const val STRAIGHT_ANGLE = 180.0

    fun apply(function: MathFunction, x: Double, angleMode: AngleMode): Double = when (function) {
        MathFunction.SIN -> trig(x, angleMode, ::sin)
        MathFunction.COS -> trig(x, angleMode, ::cos)
        MathFunction.TAN -> tangent(x, angleMode)
        MathFunction.ASIN -> inverseTrig(x, angleMode, ::asin)
        MathFunction.ACOS -> inverseTrig(x, angleMode, ::acos)
        MathFunction.ATAN -> fromRadians(atan(x), angleMode)
        MathFunction.LN -> logarithm(x, ::ln)
        MathFunction.LOG -> logarithm(x, ::log10)
        MathFunction.SQRT -> if (x >= 0.0) sqrt(x) else Double.NaN
        MathFunction.ABS -> abs(x)
        MathFunction.EXP -> exp(x)
    }

    private inline fun trig(x: Double, angleMode: AngleMode, function: (Double) -> Double): Double {
        val radians = toRadians(x, angleMode)
        return snapToZero(function(radians), radians)
    }

    /** `asin`/`acos` só existem em [-1, 1]. */
    private inline fun inverseTrig(x: Double, angleMode: AngleMode, function: (Double) -> Double): Double =
        if (abs(x) > 1.0) Double.NaN else fromRadians(function(x), angleMode)

    /** Logaritmos só existem para x > 0 (`ln(0)` é erro de domínio, não -∞). */
    private inline fun logarithm(x: Double, function: (Double) -> Double): Double = if (x > 0.0) function(x) else Double.NaN

    private fun tangent(x: Double, angleMode: AngleMode): Double {
        val radians = toRadians(x, angleMode)
        val atAsymptote = if (angleMode == AngleMode.DEG) (x - RIGHT_ANGLE) % STRAIGHT_ANGLE == 0.0 else abs(cos(radians)) < TAN_ASYMPTOTE
        return if (atAsymptote) Double.NaN else snapToZero(tan(radians), radians)
    }

    private fun toRadians(x: Double, angleMode: AngleMode) = if (angleMode == AngleMode.DEG) Math.toRadians(x) else x

    private fun fromRadians(radians: Double, angleMode: AngleMode) = if (angleMode == AngleMode.DEG) Math.toDegrees(radians) else radians

    private fun snapToZero(result: Double, radians: Double) = if (abs(result) < TRIG_ZERO_SNAP &&
        abs(radians) > TRIG_MIN_ARGUMENT
    ) {
        0.0
    } else {
        result
    }
}
