package com.br.persistentcalculator.feature.graph.domain.viewport

import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenMapperTest {
    private val viewport = Viewport(xMin = -10.0, xMax = 10.0, yMin = -5.0, yMax = 5.0)
    private val mapper = ScreenMapper(viewport, widthPx = 400, heightPx = 200)

    @Test
    fun `given viewport corners when mapped then top left is origin and bottom right is the size`() {
        assertEquals(0.0, mapper.toScreenX(-10.0), 0.0)
        assertEquals(0.0, mapper.toScreenY(5.0), 0.0)
        assertEquals(400.0, mapper.toScreenX(10.0), 0.0)
        assertEquals(200.0, mapper.toScreenY(-5.0), 0.0)
    }

    @Test
    fun `given larger y when mapped then screen y is smaller`() {
        assertEquals(100.0, mapper.toScreenY(0.0), 0.0)
        assertTrue(mapper.toScreenY(2.0) < mapper.toScreenY(1.0))
    }

    @Test
    fun `given pixel when mapped to world then it inverts the screen mapping`() {
        assertEquals(0.0, mapper.toWorldX(200.0), 0.0)
        assertEquals(5.0, mapper.toWorldY(0.0), 0.0)
        assertEquals(-5.0, mapper.toWorldY(200.0), 0.0)
    }

    @Test
    fun `given points in several viewports when mapped there and back then it is the identity`() {
        val viewports = listOf(
            viewport,
            Viewport(1e6, 1e6 + 1e-3, -1e-6, 1e-6),
            Viewport(-1e8, 1e8, 1e3, 1e3 + 1e-4),
            Viewport(123.456, 123.457, -0.25, 7.5),
        )
        viewports.forEach { current ->
            val roundTrip = ScreenMapper(current, widthPx = 1080, heightPx = 1920)
            (0..20).forEach { step ->
                val x = current.xMin + current.width * step / 20 * 1.3 - current.width * 0.15
                val y = current.yMin + current.height * step / 20 * 1.3 - current.height * 0.15
                val backX = roundTrip.toWorldX(roundTrip.toScreenX(x))
                val backY = roundTrip.toWorldY(roundTrip.toScreenY(y))

                assertTrue("$current x=$x back=$backX", abs(backX - x) <= 1e-9 * max(1.0, abs(x)))
                assertTrue("$current y=$y back=$backY", abs(backY - y) <= 1e-9 * max(1.0, abs(y)))
            }
        }
    }

    @Test
    fun `given non positive size when created then it maps as a single pixel`() {
        val degenerate = ScreenMapper(viewport, widthPx = 0, heightPx = -3)

        assertEquals(1.0, degenerate.toScreenX(10.0), 0.0)
        assertEquals(1.0, degenerate.toScreenY(-5.0), 0.0)
    }
}
