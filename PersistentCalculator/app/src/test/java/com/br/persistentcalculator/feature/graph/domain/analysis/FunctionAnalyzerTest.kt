package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.FunctionAnalysis
import com.br.persistentcalculator.feature.graph.domain.model.PlotFunction
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import java.math.BigDecimal
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Spec 12, R1.1 e R1.6: o exemplo do design (`x² − 4` e `x`), modo de ângulo, funções ocultas e truncamento. */
class FunctionAnalyzerTest {
    private val parser = FunctionDefinitionParser(ExpressionEngine())
    private val analyzer = FunctionAnalyzer(RootFinder(), ExtremaFinder(), IntersectionFinder(RootFinder()))
    private val standard = Viewport(xMin = -10.0, xMax = 10.0, yMin = -10.0, yMax = 10.0)

    private fun function(id: String, definition: String, isVisible: Boolean = true): PlotFunction {
        val compiled = parser.parse(definition) as? ExpressionResult.Success ?: error("$definition não compila")
        return PlotFunction(id = id, source = definition, compiled = compiled.value, colorIndex = 0, isVisible = isVisible)
    }

    private fun List<CriticalPoint>.ofType(type: CriticalPointType) = filter { it.type == type }

    @Test
    fun `given a cancellation check when analyzed then it runs before each finder`() {
        var checks = 0

        analyzer.analyze(listOf(function("p", "x^2-4"), function("l", "x")), standard, AngleMode.RAD) { checks++ }

        // Raízes e extremos de cada uma das 2 funções e as interseções do par.
        assertEquals(5, checks)
    }

    @Test
    fun `given the check reports cancellation when analyzed then the analysis stops there`() {
        var checks = 0
        val cancelled = CancellationException("pedido novo")

        val thrown = runCatching {
            analyzer.analyze(listOf(function("p", "x^2-4"), function("l", "x")), standard, AngleMode.RAD) {
                checks++
                if (checks == 2) throw cancelled
            }
        }.exceptionOrNull()

        assertSame(cancelled, thrown)
        assertEquals(2, checks)
    }

    @Test
    fun `given parabola and line when analyzed then roots and minimum belong to each function`() {
        val analysis = analyzer.analyze(listOf(function("p", "x^2-4"), function("l", "x")), standard, AngleMode.RAD)

        val parabola = analysis.pointsByFunction.getValue("p")
        assertEquals(listOf(-2.0, 2.0), parabola.ofType(CriticalPointType.ROOT).map { it.x }.map { Math.round(it * 1e9) / 1e9 })
        val minimum = parabola.ofType(CriticalPointType.MINIMUM).single()
        assertEquals(0.0, minimum.x, 1e-6)
        assertEquals(-4.0, minimum.y, 1e-9)
        assertTrue(parabola.ofType(CriticalPointType.MAXIMUM).isEmpty())
        assertTrue(parabola.all { it.functionIds == setOf("p") })
        val line = analysis.pointsByFunction.getValue("l")
        assertEquals(0.0, line.single().x, 1e-12)
        assertEquals(CriticalPointType.ROOT, line.single().type)
    }

    @Test
    fun `given extrema and double roots found by search when analyzed then x is the shortest decimal that is as good`() {
        val analysis = analyzer.analyze(
            listOf(function("p", "x^2-4"), function("s", "x^2"), function("t", "(x-1)^2")),
            standard,
            AngleMode.RAD,
        )

        val minimum = analysis.pointsByFunction.getValue("p").ofType(CriticalPointType.MINIMUM).single()
        assertEquals(0.0, minimum.x, 0.0)
        assertEquals(-4.0, minimum.y, 0.0)
        val square = analysis.pointsByFunction.getValue("s")
        assertEquals(listOf(0.0, 0.0), square.map { it.x })
        assertEquals(1.0, analysis.pointsByFunction.getValue("t").ofType(CriticalPointType.MINIMUM).single().x, 0.0)
    }

    @Test
    fun `given sine maximum when analyzed then x keeps only the digits double precision can tell apart`() {
        val analysis = analyzer.analyze(listOf(function("s", "sin(x)")), Viewport(0.0, 3.0, -2.0, 2.0), AngleMode.RAD)

        val maximum = analysis.pointsByFunction.getValue("s").ofType(CriticalPointType.MAXIMUM).single()
        assertEquals(PI / 2, maximum.x, 1e-7)
        val digits = BigDecimal(maximum.x.toString()).stripTrailingZeros().precision()
        assertTrue("x = ${maximum.x} tem $digits algarismos", digits <= 10)
        assertEquals(1.0, maximum.y, 1e-15)
    }

    @Test
    fun `given simple roots and crossings when analyzed then they keep full precision`() {
        val analysis = analyzer.analyze(
            listOf(function("s", "sin(x)"), function("c", "cos(x)")),
            Viewport(2.0, 4.0, -2.0, 2.0),
            AngleMode.RAD,
        )

        assertEquals(PI, analysis.pointsByFunction.getValue("s").ofType(CriticalPointType.ROOT).single().x, 1e-13)
        assertEquals(5 * PI / 4, analysis.intersections.single().x, 1e-13)
    }

    @Test
    fun `given parabola and line when analyzed then their intersections name both functions`() {
        val analysis = analyzer.analyze(listOf(function("p", "x^2-4"), function("l", "x")), standard, AngleMode.RAD)

        val expected = listOf((1 - sqrt(17.0)) / 2, (1 + sqrt(17.0)) / 2)
        assertEquals(2, analysis.intersections.size)
        analysis.intersections.zip(expected).forEach { (point, x) ->
            assertEquals(CriticalPointType.INTERSECTION, point.type)
            assertEquals(x, point.x, 1e-9)
            assertEquals(x, point.y, 1e-9)
            assertEquals(setOf("p", "l"), point.functionIds)
        }
    }

    @Test
    fun `given root found numerically when analyzed then its y is exactly zero`() {
        val analysis = analyzer.analyze(listOf(function("s", "sin(x)")), standard, AngleMode.RAD)

        val roots = analysis.pointsByFunction.getValue("s").ofType(CriticalPointType.ROOT)
        assertEquals(7, roots.size)
        roots.forEachIndexed { index, root -> assertEquals((index - 3) * PI, root.x, 1e-9) }
        assertTrue(roots.all { it.y == 0.0 })
    }

    @Test
    fun `given degrees when analyzed then the function is read in degrees`() {
        val analysis = analyzer.analyze(listOf(function("s", "sin(x)")), standard, AngleMode.DEG)

        assertEquals(listOf(CriticalPointType.ROOT), analysis.pointsByFunction.getValue("s").map { it.type })
    }

    @Test
    fun `given points of one function when analyzed then they are ordered by x`() {
        val points = analyzer.analyze(listOf(function("c", "cos(x)")), standard, AngleMode.RAD).pointsByFunction.getValue("c")

        assertEquals(points.sortedBy { it.x }, points)
        assertTrue(points.ofType(CriticalPointType.MAXIMUM).isNotEmpty())
    }

    @Test
    fun `given hidden function when analyzed then it has no points and no intersections`() {
        val analysis = analyzer.analyze(listOf(function("p", "x^2-4"), function("l", "x", isVisible = false)), standard, AngleMode.RAD)

        assertEquals(setOf("p"), analysis.pointsByFunction.keys)
        assertTrue(analysis.intersections.isEmpty())
    }

    @Test
    fun `given three functions when analyzed then every pair is intersected`() {
        val functions = listOf(function("a", "x"), function("b", "-x"), function("c", "2"))

        val pairs = analyzer.analyze(functions, standard, AngleMode.RAD).intersections.map { it.functionIds }.toSet()

        assertEquals(setOf(setOf("a", "b"), setOf("a", "c"), setOf("b", "c")), pairs)
    }

    @Test
    fun `given more than fifty points when analyzed then the first fifty are kept and the function is marked`() {
        val analysis = analyzer.analyze(listOf(function("fast", "sin(10*x)"), function("p", "x^2-4")), standard, AngleMode.RAD)

        val points = analysis.pointsByFunction.getValue("fast")
        assertEquals(FunctionAnalyzer.MAX_POINTS_PER_FUNCTION, points.size)
        assertEquals(points.sortedBy { it.x }, points)
        assertTrue("começa pela esquerda: ${points.first()}", points.first().x < -9.5)
        assertEquals(setOf("fast"), analysis.truncatedFunctionIds)
    }

    @Test
    fun `given no visible function when analyzed then the analysis is empty`() {
        assertEquals(FunctionAnalysis.EMPTY, analyzer.analyze(emptyList(), standard, AngleMode.RAD))
    }
}
