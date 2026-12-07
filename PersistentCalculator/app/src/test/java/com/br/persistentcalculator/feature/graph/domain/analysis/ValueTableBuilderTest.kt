package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.feature.graph.domain.model.PlotFunction
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spec 12, R2: `x` exatos em `BigDecimal`, colunas das funções visíveis, `NaN` fora do domínio e teto de 200 linhas. */
class ValueTableBuilderTest {
    private val parser = FunctionDefinitionParser(ExpressionEngine())
    private val builder = ValueTableBuilder()

    private fun function(id: String, definition: String, isVisible: Boolean = true): PlotFunction {
        val compiled = parser.parse(definition) as? ExpressionResult.Success ?: error("$definition não compila")
        return PlotFunction(id = id, source = definition, compiled = compiled.value, colorIndex = 0, isVisible = isVisible)
    }

    @Test
    fun `given start minus one and step one tenth when built up to one then x values are exact`() {
        val table = builder.build(listOf(function("x", "x")), BigDecimal("-1"), BigDecimal("0.1"), BigDecimal("1"), AngleMode.RAD)

        assertEquals(21, table.rows.size)
        assertEquals(0, BigDecimal("0.3").compareTo(table.rows[13].x))
        assertEquals("0.3", table.rows[13].x.toPlainString())
        assertEquals(0, BigDecimal.ONE.compareTo(table.rows.last().x))
        assertFalse(table.isTruncated)
    }

    @Test
    fun `given visible functions when built then there is one column per visible function in order`() {
        val functions = listOf(function("a", "x^2"), function("hidden", "x", isVisible = false), function("b", "2x"))

        val table = builder.build(functions, BigDecimal("1"), BigDecimal("1"), BigDecimal("3"), AngleMode.RAD)

        assertEquals(listOf("a", "b"), table.functionIds)
        assertEquals(listOf(listOf(1.0, 2.0), listOf(4.0, 4.0), listOf(9.0, 6.0)), table.rows.map { it.values })
    }

    @Test
    fun `given x outside the domain when built then the value is NaN`() {
        val table = builder.build(listOf(function("r", "sqrt(x)")), BigDecimal("-1"), BigDecimal("1"), BigDecimal("1"), AngleMode.RAD)

        assertTrue(table.rows[0].values.single().isNaN())
        assertEquals(1.0, table.rows[2].values.single(), 0.0)
    }

    @Test
    fun `given degrees when built then functions are read in degrees`() {
        val table = builder.build(listOf(function("s", "sin(x)")), BigDecimal("90"), BigDecimal("90"), BigDecimal("90"), AngleMode.DEG)

        assertEquals(1.0, table.rows.single().values.single(), 1e-15)
    }

    @Test
    fun `given more than two hundred rows when built then it stops at two hundred and says so`() {
        val table = builder.build(listOf(function("x", "x")), BigDecimal.ZERO, BigDecimal("0.001"), BigDecimal("10"), AngleMode.RAD)

        assertEquals(ValueTableBuilder.MAX_ROWS, table.rows.size)
        assertEquals("0.199", table.rows.last().x.toPlainString())
        assertTrue(table.isTruncated)
    }

    @Test
    fun `given exactly two hundred rows when built then it is not truncated`() {
        val table = builder.build(listOf(function("x", "x")), BigDecimal.ONE, BigDecimal.ONE, BigDecimal("200"), AngleMode.RAD)

        assertEquals(200, table.rows.size)
        assertFalse(table.isTruncated)
    }

    @Test
    fun `given end before start when built then the table has no rows`() {
        assertTrue(builder.build(listOf(function("x", "x")), BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ONE, AngleMode.RAD).rows.isEmpty())
    }

    @Test
    fun `given step zero or negative when built then it is rejected`() {
        listOf(BigDecimal.ZERO, BigDecimal("-0.5")).forEach { step ->
            assertThrows(IllegalArgumentException::class.java) {
                builder.build(listOf(function("x", "x")), BigDecimal.ZERO, step, BigDecimal.TEN, AngleMode.RAD)
            }
        }
    }
}
