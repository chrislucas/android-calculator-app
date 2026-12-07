package com.br.persistentcalculator.feature.graph.domain.sampling

import com.br.persistentcalculator.feature.graph.domain.GraphTestFunctions
import com.br.persistentcalculator.feature.graph.domain.model.PlotSegment
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FunctionSamplerTest {
    private val sampler = FunctionSampler(DiscontinuityDetector())
    private val square = Viewport(-10.0, 10.0, -10.0, 10.0)

    private fun sample(definition: String, viewport: Viewport = square, widthPx: Int = 1080, heightPx: Int = 1080) =
        sampler.sample(GraphTestFunctions.of(definition), viewport, widthPx, heightPx)

    private fun List<PlotSegment>.pairs(): List<Pair<Double, Double>> =
        flatMap { segment -> (0 until segment.size - 1).map { segment.xs[it] to segment.xs[it + 1] } }

    /** Nenhum par de pontos consecutivos de um mesmo segmento tem [asymptote] entre eles. */
    private fun assertNoPairCrosses(segments: List<PlotSegment>, asymptotes: List<Double>) {
        segments.pairs().forEach { (left, right) ->
            asymptotes.forEach { asymptote ->
                assertTrue("o par [$left, $right] atravessa a assíntota $asymptote", !(left <= asymptote && asymptote <= right))
            }
        }
    }

    @Test
    fun `given straight line when sampled then it is one segment from edge to edge`() {
        val segments = sample("x", widthPx = 100)

        assertEquals(1, segments.size)
        assertEquals(-10.0, segments.single().xs.first(), 0.0)
        assertEquals(10.0, segments.single().xs.last(), 0.0)
        segments.pairs().forEach { (left, right) -> assertTrue(left < right) }
    }

    @Test
    fun `given flat function when sampled then it takes one point per pixel without refinement`() {
        assertEquals(101, sample("3", widthPx = 100).single().size)
    }

    @Test
    fun `given tan from minus ten to ten when sampled then it has seven segments and no pair crosses an asymptote`() {
        val asymptotes = (-3..2).map { PI / 2 + it * PI }

        listOf(1080, 333, 720).forEach { width ->
            val segments = sample("tan(x)", widthPx = width, heightPx = 1920)

            assertEquals("largura $width", 7, segments.size)
            assertNoPairCrosses(segments, asymptotes)
        }
    }

    @Test
    fun `given one over x when sampled then it has two segments and no pair crosses zero`() {
        listOf(1080, 1000, 333).forEach { width ->
            val segments = sample("1/x", widthPx = width)

            assertEquals("largura $width", 2, segments.size)
            assertNoPairCrosses(segments, listOf(0.0))
        }
    }

    @Test
    fun `given step function when sampled then the jump is never drawn as a vertical line`() {
        listOf(1080, 1000, 333).forEach { width ->
            val segments = sample("6*abs(x)/x", viewport = Viewport(-10.0, 10.0, -5.0, 5.0), widthPx = width)

            assertEquals("largura $width", 2, segments.size)
            assertNoPairCrosses(segments, listOf(0.0))
        }
    }

    @Test
    fun `given step smaller than the viewport and no sample on the jump when sampled then it is not drawn as a vertical line`() {
        // O salto de 2 é menor que a altura (16): o detector não o vê, e nenhuma amostra cai em x = 0, onde abs(x)/x é NaN.
        listOf(0.317, 0.0123456, 1.0 / 3).forEach { shift ->
            val viewport = Viewport(-10.0 - shift, 10.0 - shift, -8.0, 8.0)

            val segments = sample("abs(x)/x", viewport = viewport, widthPx = 1500, heightPx = 1200)

            assertEquals("deslocado $shift", 2, segments.size)
            assertNoPairCrosses(segments, listOf(0.0))
        }
    }

    @Test
    fun `given steep but continuous sigmoid when sampled then it stays one segment`() {
        assertEquals(1, sample("atan(1000000x)").size)
    }

    @Test
    fun `given steep but continuous line when sampled then it stays one segment`() {
        assertEquals(1, sample("10000x").size)
    }

    @Test
    fun `given sqrt from minus five to five when sampled then the curve starts close to zero`() {
        val segments = sample("sqrt(x)", viewport = Viewport(-5.0, 5.0, -5.0, 5.0), widthPx = 100, heightPx = 100)

        val start = segments.single().xs.first()
        assertTrue("começa em $start", start >= 0.0 && start < 0.01)
    }

    @Test
    fun `given function undefined in the middle when sampled then both sides are kept`() {
        val segments = sample("sqrt(x^2-4)", widthPx = 200)

        assertEquals(2, segments.size)
        assertTrue(segments[0].xs.last() <= -2.0 && segments[0].xs.last() > -2.1)
        assertTrue(segments[1].xs.first() >= 2.0 && segments[1].xs.first() < 2.1)
    }

    @Test
    fun `given wildly oscillating function when sampled then the point budget is respected`() {
        val width = 300
        val total = sample("sin(1/x)", viewport = Viewport(-1.0, 1.0, -1.5, 1.5), widthPx = width).sumOf { it.size }

        assertTrue("$total pontos", total <= 8 * width)
    }

    @Test
    fun `given oscillation on both sides of the middle when sampled then the right side is not starved by the left`() {
        val segments = sample("sin(1/x)", viewport = Viewport(-1.0, 1.0, -1.5, 1.5), widthPx = 300)

        val left = segments.sumOf { segment -> segment.xs.count { it < 0.0 } }
        val right = segments.sumOf { segment -> segment.xs.count { it > 0.0 } }
        // A função é ímpar: um orçamento justo daria o mesmo aos dois lados. Gasto da esquerda para a direita, eram 2207 × 192.
        assertTrue("esquerda $left, direita $right", right * 3 >= left)
    }

    @Test
    fun `given values far outside the viewport when sampled then they are clamped to stay drawable as Float`() {
        val viewport = Viewport(-10.0, 10.0, -1.0, 1.0)

        val segments = sample("x^300", viewport = viewport, widthPx = 200)

        val ys = segments.flatMap { it.ys.toList() }
        assertTrue(ys.all { it >= -1.0 - 10 * 2.0 && it <= 1.0 + 10 * 2.0 })
        assertTrue(ys.all { it.toFloat().isFinite() })
    }

    @Test
    fun `given function undefined everywhere when sampled then there are no segments`() {
        assertTrue(sample("sqrt(-1-x^2)").isEmpty())
    }

    @Test
    fun `given non positive size when sampled then there are no segments`() {
        assertTrue(sample("x", widthPx = 0).isEmpty())
        assertTrue(sample("x", heightPx = -1).isEmpty())
    }

    @Test
    fun `given segments when sampled then every segment has increasing x and at least two points`() {
        sample("tan(x)").forEach { segment ->
            assertTrue(segment.size >= 2)
            (0 until segment.size - 1).forEach { assertTrue(segment.xs[it] < segment.xs[it + 1]) }
        }
    }
}
