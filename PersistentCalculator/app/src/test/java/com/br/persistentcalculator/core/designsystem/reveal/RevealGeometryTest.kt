package com.br.persistentcalculator.core.designsystem.reveal

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Casos da referência `switch-dark-and-light-theme-android` (`CircularRevealMathTest`), spec 13 R4.1 e R4.2. */
class RevealGeometryTest {
    private val size = Size(width = 1080f, height = 2400f)
    private val corners = listOf(Offset(0f, 0f), Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height))

    @Test
    fun `given unspecified origin when resolved then the center of the host is used`() {
        val origin = resolveRevealOrigin(Offset.Unspecified, hostPositionInRoot = Offset(100f, 200f), hostSize = size)

        assertEquals(Offset(540f, 1200f), origin)
    }

    @Test
    fun `given origin in root coordinates when resolved then it is converted to host coordinates`() {
        val origin = resolveRevealOrigin(Offset(640f, 1700f), hostPositionInRoot = Offset(100f, 200f), hostSize = size)

        assertEquals(Offset(540f, 1500f), origin)
    }

    @Test
    fun `given origin outside the host when resolved then it is clamped to the nearest edge`() {
        val beforeStart = resolveRevealOrigin(Offset(-50f, -10f), hostPositionInRoot = Offset.Zero, hostSize = size)
        val afterEnd = resolveRevealOrigin(Offset(5000f, 9000f), hostPositionInRoot = Offset.Zero, hostSize = size)

        assertEquals(Offset(0f, 0f), beforeStart)
        assertEquals(Offset(1080f, 2400f), afterEnd)
    }

    @Test
    fun `given origin at the center when radius is calculated then it is half the diagonal`() {
        assertEquals(hypot(540f, 1200f), calculateRevealRadius(Offset(540f, 1200f), size), DELTA)
    }

    @Test
    fun `given origin at any corner when radius is calculated then it is the whole diagonal`() {
        val diagonal = hypot(size.width, size.height)

        corners.forEach { corner -> assertEquals("canto $corner", diagonal, calculateRevealRadius(corner, size), DELTA) }
    }

    @Test
    fun `given button below the center when radius is calculated then it reaches the farthest corner`() {
        // Cantos de cima ≈ 1594,2 (mais distantes); cantos de baixo ≈ 1049,6.
        val radius = calculateRevealRadius(Offset(540f, 1500f), size)

        assertEquals(1594.24f, radius, 0.01f)
    }

    @Test
    fun `given any origin when the circle has the calculated radius then it covers the four corners`() {
        listOf(Offset(10f, 10f), Offset(900f, 300f), Offset(200f, 2300f), Offset(540f, 1200f)).forEach { origin ->
            val radius = calculateRevealRadius(origin, size)
            corners.forEach { corner ->
                assertTrue("canto $corner fora do círculo (origem $origin)", (corner - origin).getDistance() <= radius + DELTA)
            }
        }
    }

    private companion object {
        const val DELTA = 0.001f
    }
}
