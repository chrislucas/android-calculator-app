package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.evaluator.BigDecimalRpnEvaluator
import com.br.persistentcalculator.core.expression.evaluator.DoubleRpnEvaluator
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.Token
import com.br.persistentcalculator.core.expression.parser.ShuntingYardConverter
import java.math.BigDecimal

/**
 * Expressão já validada e convertida para RPN: compile uma vez, avalie muitas (gráficos).
 * Imutável e *thread-safe*.
 */
class CompiledExpression internal constructor(private val rpn: List<Token>) {
    /** RPN legível: `2 3 4 × +`. */
    val postfixNotation: String = ShuntingYardConverter.toPostfixNotation(rpn)

    /** Variáveis que a expressão usa (subconjunto das permitidas na compilação). */
    val variables: Set<String> = rpn.filterIsInstance<Token.Variable>().mapTo(linkedSetOf()) { it.name }

    private val doubleEvaluator = DoubleRpnEvaluator(rpn)
    private val xIndex = doubleEvaluator.variableNames.indexOf(GRAPH_VARIABLE)

    fun evaluate(context: EvaluationContext = EvaluationContext()): ExpressionResult<BigDecimal> =
        BigDecimalRpnEvaluator.evaluate(rpn, context)

    /** Avaliação em `Double`: erro vira `NaN` (ou ±∞), nunca exceção. Variável ausente do mapa vale `NaN`. */
    fun evaluateDouble(variableValues: Map<String, Double> = emptyMap(), angleMode: AngleMode = AngleMode.RAD): Double {
        val names = doubleEvaluator.variableNames
        return doubleEvaluator.evaluate(DoubleArray(names.size) { variableValues[names[it]] ?: Double.NaN }, angleMode)
    }

    /** Atalho dos gráficos de uma variável: [x] é o valor de `x`; outras variáveis valem `NaN`. */
    fun evaluateDouble(x: Double, angleMode: AngleMode = AngleMode.RAD): Double {
        val values = DoubleArray(doubleEvaluator.variableNames.size) { Double.NaN }
        if (xIndex >= 0) values[xIndex] = x
        return doubleEvaluator.evaluate(values, angleMode)
    }

    private companion object {
        const val GRAPH_VARIABLE = "x"
    }
}
