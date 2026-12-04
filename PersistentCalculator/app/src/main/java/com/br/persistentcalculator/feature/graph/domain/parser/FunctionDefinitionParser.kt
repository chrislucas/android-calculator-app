package com.br.persistentcalculator.feature.graph.domain.parser

import com.br.persistentcalculator.core.expression.CompiledExpression
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.ExpressionResult

/**
 * Lê a definição de uma função (spec 10, R1): `x^2`, `y = x^2` ou `f(x) = x^2`. A única variável permitida é `x`; uma
 * constante (`3`) também vale. Qualquer outro identificador devolve o erro do motor.
 *
 * O prefixo é trocado por espaços do mesmo tamanho, e não cortado: o lexer ignora espaços, então a posição de um erro
 * continua sendo a do texto digitado (`y = t+1` acusa o `t` na posição 4).
 */
class FunctionDefinitionParser(private val engine: ExpressionEngine) {
    fun parse(definition: String): ExpressionResult<CompiledExpression> = engine.compile(blankPrefix(definition), setOf(VARIABLE))

    private fun blankPrefix(definition: String): String {
        val prefixLength = PREFIX.find(definition)?.value?.length ?: return definition
        return " ".repeat(prefixLength) + definition.substring(prefixLength)
    }

    companion object {
        const val VARIABLE = "x"
        private val PREFIX = Regex("""^\s*(?:y|f\s*\(\s*x\s*\))\s*=""")
    }
}
