package com.br.persistentcalculator.feature.graph.domain.model

import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlotFunctionTest {
    private val compiled = (ExpressionEngine().compile("sin(x)", setOf("x")) as ExpressionResult.Success).value

    @Test
    fun `given plot function when converted to real function then it evaluates in the angle mode`() {
        val function = PlotFunction(id = "f1", source = "y = sin(x)", compiled = compiled, colorIndex = 0)

        assertEquals(1.0, function.asRealFunction(AngleMode.DEG)(90.0), 1e-15)
        assertEquals(1.0, function.asRealFunction(AngleMode.RAD)(Math.PI / 2), 1e-15)
    }

    @Test
    fun `given plot function when created then it is visible by default`() {
        assertTrue(PlotFunction(id = "f1", source = "sin(x)", compiled = compiled, colorIndex = 2).isVisible)
    }
}
