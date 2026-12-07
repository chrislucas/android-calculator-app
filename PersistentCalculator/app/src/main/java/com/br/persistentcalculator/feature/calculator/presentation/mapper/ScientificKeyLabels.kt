package com.br.persistentcalculator.feature.calculator.presentation.mapper

import androidx.annotation.StringRes
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.feature.calculator.domain.editor.CalculatorKey

/** Rótulo visível e descrição falada de uma tecla. */
data class KeyLabel(@param:StringRes val label: Int, @param:StringRes val description: Int)

/**
 * Textos das teclas científicas a partir da tecla já resolvida pelo `ScientificKeyLayout`: o `2nd` troca rótulo e descrição
 * sem uma segunda tabela de inversas.
 */
object ScientificKeyLabels {
    fun labelFor(key: CalculatorKey.ScientificKey): KeyLabel = when (key) {
        is CalculatorKey.Function -> labelFor(key.function)

        is CalculatorKey.Constant -> when (key.constant) {
            MathConstant.PI -> KeyLabel(R.string.pi, R.string.cd_pi)
            MathConstant.E -> KeyLabel(R.string.e, R.string.cd_e)
        }

        CalculatorKey.Square -> KeyLabel(R.string.pow2, R.string.cd_pow2)

        CalculatorKey.Power -> KeyLabel(R.string.powy, R.string.cd_powy)

        CalculatorKey.Reciprocal -> KeyLabel(R.string.inv, R.string.cd_inv)

        CalculatorKey.Factorial -> KeyLabel(R.string.factorial, R.string.cd_factorial)

        CalculatorKey.ExpOfE -> KeyLabel(R.string.exp, R.string.cd_exp)

        CalculatorKey.TenToThePower -> KeyLabel(R.string.ten_pow, R.string.cd_ten_pow)
    }

    /** Rótulo curto (`DEG`/`RAD`) e nome falado (`graus`/`radianos`). */
    fun labelFor(angleMode: AngleMode): KeyLabel = when (angleMode) {
        AngleMode.DEG -> KeyLabel(R.string.deg, R.string.cd_degrees)
        AngleMode.RAD -> KeyLabel(R.string.rad, R.string.cd_radians)
    }

    private fun labelFor(function: MathFunction): KeyLabel = when (function) {
        MathFunction.SIN -> KeyLabel(R.string.sin, R.string.cd_sin)

        MathFunction.COS -> KeyLabel(R.string.cos, R.string.cd_cos)

        MathFunction.TAN -> KeyLabel(R.string.tan, R.string.cd_tan)

        MathFunction.ASIN -> KeyLabel(R.string.asin, R.string.cd_asin)

        MathFunction.ACOS -> KeyLabel(R.string.acos, R.string.cd_acos)

        MathFunction.ATAN -> KeyLabel(R.string.atan, R.string.cd_atan)

        MathFunction.LN -> KeyLabel(R.string.ln, R.string.cd_ln)

        MathFunction.LOG -> KeyLabel(R.string.log, R.string.cd_log)

        MathFunction.SQRT -> KeyLabel(R.string.sqrt, R.string.cd_sqrt)

        MathFunction.ABS -> KeyLabel(R.string.abs, R.string.cd_abs)

        // Sem tecla própria (o eˣ do painel insere `e^(`), mas a função existe no motor.
        MathFunction.EXP -> KeyLabel(R.string.exp, R.string.cd_exp)
    }
}
