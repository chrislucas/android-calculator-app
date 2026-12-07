package com.br.persistentcalculator.feature.graph.domain

import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser

/** Funções dos testes compiladas pelo motor de verdade (o mesmo `NaN`/±∞ que a tela vai ver), em radianos. */
internal object GraphTestFunctions {
    private val parser = FunctionDefinitionParser(ExpressionEngine())

    fun of(definition: String): RealFunction {
        val compiled = parser.parse(definition) as? ExpressionResult.Success ?: error("$definition não compila")
        return { x -> compiled.value.evaluateDouble(x, AngleMode.RAD) }
    }
}
