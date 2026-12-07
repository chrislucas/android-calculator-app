package com.br.persistentcalculator.core.ui.format

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.model.MathFunction

/**
 * Nome de cada função no idioma da tela: o mesmo da tecla (`sen`, `tg`, `sen⁻¹` em pt-BR). As funções fora do mapa
 * (`ln`, `log`, `√`, `abs`, `exp`) escrevem-se igual em todos os idiomas e usam a grafia preferida do motor.
 */
object FunctionNames {
    private val RESOURCES: Map<MathFunction, Int> = mapOf(
        MathFunction.SIN to R.string.sin,
        MathFunction.COS to R.string.cos,
        MathFunction.TAN to R.string.tan,
        MathFunction.ASIN to R.string.asin,
        MathFunction.ACOS to R.string.acos,
        MathFunction.ATAN to R.string.atan,
    )

    @StringRes
    fun resourceFor(function: MathFunction): Int? = RESOURCES[function]

    /** Os nomes traduzíveis, já lidos dos resources, para o [ExpressionFormatter]. */
    @Composable
    fun localized(): Map<MathFunction, String> = RESOURCES.mapValues { (_, res) -> stringResource(res) }
}

@Composable
fun functionName(function: MathFunction): String =
    FunctionNames.resourceFor(function)?.let { stringResource(it) } ?: function.preferredSpelling
