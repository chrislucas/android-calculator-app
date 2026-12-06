package com.br.persistentcalculator.feature.graph.domain.model

import com.br.persistentcalculator.feature.graph.domain.viewport.ScreenMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewportTest {
    private val square = Viewport(xMin = -10.0, xMax = 10.0, yMin = -10.0, yMax = 10.0)

    private fun assertValid(viewport: Viewport) {
        assertTrue("$viewport", viewport.xMax > viewport.xMin && viewport.yMax > viewport.yMin)
        assertTrue("$viewport", viewport.width >= MIN_SPAN && viewport.width <= MAX_SPAN)
        assertTrue("$viewport", viewport.height >= MIN_SPAN && viewport.height <= MAX_SPAN)
    }

    @Test
    fun `given inverted or non finite bounds when created then it is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { Viewport(1.0, -1.0, -1.0, 1.0) }
        assertThrows(IllegalArgumentException::class.java) { Viewport(-1.0, 1.0, 0.0, 0.0) }
        assertThrows(IllegalArgumentException::class.java) { Viewport(Double.NaN, 1.0, -1.0, 1.0) }
    }

    @Test
    fun `given viewport when panned then it moves by the delta in world units`() {
        val panned = square.pan(deltaX = 3.0, deltaY = -2.5)

        assertEquals(Viewport(-7.0, 13.0, -12.5, 7.5), panned)
    }

    @Test
    fun `given non finite delta when panned then viewport is unchanged`() {
        assertEquals(square, square.pan(Double.NaN, 1.0))
        assertEquals(square, square.pan(1.0, Double.POSITIVE_INFINITY))
    }

    @Test
    fun `given huge pan when applied then viewport stays valid`() {
        val panned = square.pan(1e300, -1e300)

        assertValid(panned)
        assertTrue(panned.xMin.isFinite() && panned.yMax.isFinite())
    }

    @Test
    fun `given factor two when zoomed then width and height are halved`() {
        val zoomed = square.zoom(factor = 2.0, focusX = 0.0, focusY = 0.0)

        assertEquals(Viewport(-5.0, 5.0, -5.0, 5.0), zoomed)
    }

    @Test
    fun `given factor below one when zoomed then it zooms out`() {
        assertEquals(Viewport(-20.0, 20.0, -20.0, 20.0), square.zoom(0.5, 0.0, 0.0))
    }

    @Test
    fun `given focus point when zoomed then it maps to the same pixel before and after`() {
        val focuses = listOf(0.0 to 0.0, 3.7 to -8.2, -9.9 to 9.9, 25.0 to -40.0)
        listOf(1.7, 0.3, 50.0).forEach { factor ->
            focuses.forEach { (focusX, focusY) ->
                val before = ScreenMapper(square, widthPx = 1080, heightPx = 1920)
                val after = ScreenMapper(square.zoom(factor, focusX, focusY), widthPx = 1080, heightPx = 1920)

                assertEquals(before.toScreenX(focusX), after.toScreenX(focusX), 1e-6)
                assertEquals(before.toScreenY(focusY), after.toScreenY(focusY), 1e-6)
            }
        }
    }

    @Test
    fun `given extreme zoom in when applied then width stops at the minimum`() {
        val zoomed = square.zoom(1e30, 1.0, 1.0)

        assertValid(zoomed)
        assertEquals(MIN_SPAN, zoomed.width, 1e-15)
    }

    @Test
    fun `given extreme zoom out when applied then width stops at the maximum`() {
        val zoomed = square.zoom(1e-30, 0.0, 0.0)

        assertValid(zoomed)
        assertEquals(MAX_SPAN, zoomed.width, 1.0)
    }

    @Test
    fun `given viewport far from origin when zoomed in to the limit then bounds stay distinct`() {
        val far = Viewport(1e9 - 1.0, 1e9 + 1.0, -1.0, 1.0)

        val zoomed = far.zoom(1e30, 1e9, 0.0)

        assertValid(zoomed)
    }

    @Test
    fun `given invalid factor when zoomed then viewport is unchanged`() {
        listOf(0.0, -2.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { factor ->
            assertEquals(square, square.zoom(factor, 0.0, 0.0))
        }
        assertEquals(square, square.zoom(2.0, Double.NaN, 0.0))
    }

    @Test
    fun `given different factors per axis when zoomed then only that axis changes`() {
        val zoomed = square.zoomAxes(factorX = 2.0, factorY = 1.0, focusX = 0.0, focusY = 0.0)

        assertEquals(Viewport(-5.0, 5.0, -10.0, 10.0), zoomed)
    }

    @Test
    fun `given margin fraction when expanded then each side grows by that fraction of the span`() {
        val expanded = Viewport(xMin = 0.0, xMax = 4.0, yMin = -1.0, yMax = 1.0).expandedBy(0.25)

        assertEquals(Viewport(xMin = -1.0, xMax = 5.0, yMin = -1.5, yMax = 1.5), expanded)
    }

    @Test
    fun `given zero negative or non finite fraction when expanded then viewport is unchanged`() {
        listOf(0.0, -0.25, Double.NaN, Double.POSITIVE_INFINITY).forEach { assertEquals("$it", square, square.expandedBy(it)) }
    }

    @Test
    fun `given viewport near the maximum span when expanded then it stays valid`() {
        val huge = Viewport(xMin = -4e8, xMax = 4e8, yMin = -4e8, yMax = 4e8)

        assertValid(huge.expandedBy(0.25))
    }

    @Test
    fun `given aspect ratio when standard is built then x spans minus ten to ten with square units`() {
        assertEquals(Viewport(-10.0, 10.0, -20.0, 20.0), Viewport.standard(aspectRatio = 2.0))
        assertEquals(Viewport(-10.0, 10.0, -5.0, 5.0), Viewport.standard(aspectRatio = 0.5))
    }

    @Test
    fun `given invalid aspect ratio when standard is built then it is square`() {
        listOf(0.0, -1.0, Double.NaN).forEach { assertEquals(square, Viewport.standard(it)) }
    }

    private companion object {
        const val MIN_SPAN = 1e-9
        const val MAX_SPAN = 1e9
    }
}
