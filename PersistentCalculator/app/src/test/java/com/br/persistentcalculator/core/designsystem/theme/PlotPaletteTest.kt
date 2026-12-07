package com.br.persistentcalculator.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlotPaletteTest {
    private val darkBackgrounds =
        listOf(CalculatorPalettes.Dark.background, CalculatorPalettes.Dark.keySurface, Color(0xFF141218), Color(0xFF1D1B20))
    private val lightBackgrounds = listOf(CalculatorPalettes.Light.background, Color.White, Color(0xFFFEF7FF), Color(0xFFF3EDF7))

    @Test
    fun `given both themes when the palette is read then each has six colors`() {
        assertEquals(PlotPalette.SIZE, PlotPalette.dark.size)
        assertEquals(PlotPalette.SIZE, PlotPalette.light.size)
    }

    @Test
    fun `given dark backgrounds when each curve color is drawn then contrast is at least 3 to 1`() {
        assertContrast(PlotPalette.dark, darkBackgrounds)
    }

    @Test
    fun `given light backgrounds when each curve color is drawn then contrast is at least 3 to 1`() {
        assertContrast(PlotPalette.light, lightBackgrounds)
    }

    @Test
    fun `given dark palette when seen with each color vision then every pair stays apart`() {
        assertDistinguishable(PlotPalette.dark)
    }

    @Test
    fun `given light palette when seen with each color vision then every pair stays apart`() {
        assertDistinguishable(PlotPalette.light)
    }

    @Test
    fun `given app backgrounds when colors are picked then each theme gets its variant and the index wraps`() {
        assertEquals(PlotPalette.dark, PlotPalette.colorsFor(CalculatorPalettes.Dark.background))
        assertEquals(PlotPalette.light, PlotPalette.colorsFor(CalculatorPalettes.Light.background))
        assertEquals(PlotPalette.dark[1], PlotPalette.color(index = 7, background = CalculatorPalettes.Dark.background))
    }

    private fun assertContrast(colors: List<Color>, backgrounds: List<Color>) {
        colors.forEach { color ->
            backgrounds.forEach { background ->
                val ratio = contrast(color, background)
                assertTrue("$color × $background = $ratio", ratio >= MIN_CONTRAST)
            }
        }
    }

    private fun assertDistinguishable(colors: List<Color>) {
        ColorVision.entries.forEach { vision ->
            val labs = colors.map { lab(vision.simulate(linear(it))) }
            labs.indices.forEach { first ->
                (first + 1 until labs.size).forEach { second ->
                    val distance = distance(labs[first], labs[second])
                    assertTrue("$vision: ${colors[first]} × ${colors[second]} = $distance", distance >= MIN_DELTA_E)
                }
            }
        }
    }

    /** Matrizes de Machado, Oliveira e Fernandes (2009), severidade 1.0, sobre RGB linear. */
    private enum class ColorVision(private val matrix: DoubleArray) {
        NORMAL(doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0)),
        PROTANOPIA(doubleArrayOf(0.152286, 1.052583, -0.204868, 0.114503, 0.786281, 0.099216, -0.003882, -0.048116, 1.051998)),
        DEUTERANOPIA(doubleArrayOf(0.367322, 0.860646, -0.227968, 0.280085, 0.672501, 0.047413, -0.011820, 0.042940, 0.968881)),
        TRITANOPIA(doubleArrayOf(1.255528, -0.076749, -0.178779, -0.078411, 0.930809, 0.147602, 0.004733, 0.691367, 0.303900)),
        ;

        fun simulate(rgb: DoubleArray): DoubleArray = DoubleArray(3) { row ->
            (0 until 3).sumOf { column -> matrix[row * 3 + column] * rgb[column] }.coerceIn(0.0, 1.0)
        }
    }

    private fun linear(color: Color): DoubleArray = floatArrayOf(color.red, color.green, color.blue).map { channel ->
        val value = channel.toDouble()
        if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
    }.toDoubleArray()

    private fun relativeLuminance(color: Color): Double = linear(color).let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }

    private fun contrast(first: Color, second: Color): Double {
        val lighter = maxOf(relativeLuminance(first), relativeLuminance(second))
        val darker = minOf(relativeLuminance(first), relativeLuminance(second))
        return (lighter + 0.05) / (darker + 0.05)
    }

    /** CIE L*a*b* (D65) a partir de RGB linear. */
    private fun lab(rgb: DoubleArray): DoubleArray {
        val (red, green, blue) = rgb.toList()
        val x = (0.4124 * red + 0.3576 * green + 0.1805 * blue) / 0.95047
        val y = 0.2126 * red + 0.7152 * green + 0.0722 * blue
        val z = (0.0193 * red + 0.1192 * green + 0.9505 * blue) / 1.08883
        fun f(value: Double) = if (value > 0.008856) cbrt(value) else 7.787 * value + 16.0 / 116.0
        return doubleArrayOf(116 * f(y) - 16, 500 * (f(x) - f(y)), 200 * (f(y) - f(z)))
    }

    private fun distance(first: DoubleArray, second: DoubleArray): Double = sqrt(first.indices.sumOf { (first[it] - second[it]).pow(2) })

    private companion object {
        const val MIN_CONTRAST = 3.0
        const val MIN_DELTA_E = 15.0
    }
}
