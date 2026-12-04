package com.br.persistentcalculator.feature.calculator.presentation.state

import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.SyntaxError
import java.math.BigDecimal

/** Regras da prévia ao vivo (R2.2 e R2.3): o que aparece abaixo da expressão enquanto o usuário digita. */
object PreviewPolicy {
    /** Número sozinho, com sinal ou em notação científica (`5`, `−0.5`, `1E+25`): a prévia o repetiria. */
    private val SINGLE_NUMBER = Regex("""^[−-]?\d*\.?\d*(E[+−-]?\d+)?$""")

    fun livePreview(expression: String, result: ExpressionResult<BigDecimal>): ResultPreview = when {
        SINGLE_NUMBER.matches(expression) -> ResultPreview.None

        else -> when (result) {
            is ExpressionResult.Success -> ResultPreview.Value(result.value)

            is ExpressionResult.Failure -> when (val error = result.error) {
                is MathError -> ResultPreview.Error(error, isFinal = false)
                is SyntaxError -> ResultPreview.None
            }
        }
    }
}
