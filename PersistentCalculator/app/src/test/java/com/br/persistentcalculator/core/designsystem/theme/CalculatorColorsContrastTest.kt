package com.br.persistentcalculator.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contraste WCAG 2.1 AA das duas paletas (spec 13, R1.3): texto normal ≥ 4,5:1; texto grande (rótulos das teclas),
 * ícones e contornos ≥ 3:1. Cor com transparência é composta sobre o fundo antes da conta.
 */
class CalculatorColorsContrastTest {
    private val palettes = listOf(CalculatorPalettes.Dark, CalculatorPalettes.Light)

    @Test
    fun `given each palette when text roles are drawn on background and keys then contrast is at least 4,5`() {
        palettes.forEach { colors ->
            listOf(colors.background, colors.keySurface).forEach { surface ->
                listOf(colors.content, colors.contentMuted, colors.accent, colors.accentSecondary).forEach { text ->
                    assertContrast(colors, text, surface, NORMAL_TEXT)
                }
            }
        }
    }

    @Test
    fun `given each palette when error is drawn then it reads as text on background and as large text on keys`() {
        palettes.forEach { colors ->
            assertContrast(colors, colors.error, colors.background, NORMAL_TEXT)
            // Só o rótulo grande da tecla AC usa o vermelho sobre a tecla.
            assertContrast(colors, colors.error, colors.keySurface, LARGE_TEXT_AND_GRAPHICS)
        }
    }

    @Test
    fun `given each palette when content is drawn on accent and error then contrast is enough`() {
        palettes.forEach { colors ->
            assertContrast(colors, colors.onAccent, colors.accent, NORMAL_TEXT)
            // Ícone de lixeira sobre o fundo vermelho de excluir.
            assertContrast(colors, colors.onError, colors.error, LARGE_TEXT_AND_GRAPHICS)
        }
    }

    @Test
    fun `given each palette when outline and axis are drawn on background then contrast is at least 3`() {
        palettes.forEach { colors ->
            assertContrast(colors, colors.outline, colors.background, LARGE_TEXT_AND_GRAPHICS)
            assertContrast(colors, colors.axisLine, colors.background, LARGE_TEXT_AND_GRAPHICS)
            assertContrast(colors, colors.content, colors.overlaySurface.compositeOver(colors.background), NORMAL_TEXT)
        }
    }

    @Test
    fun `given dark palette when compared with the original look then every color is the same`() {
        val dark = CalculatorPalettes.Dark

        assertTrue(dark.isDark)
        assertEquals(Color(0xFF000000), dark.background)
        assertEquals(Color(0xFF262626), dark.keySurface)
        assertEquals(Color(0xFF262626).copy(alpha = 0.9f), dark.overlaySurface)
        assertEquals(Color.White, dark.content)
        assertEquals(Color(0xFF9E9E9E), dark.contentMuted)
        assertEquals(Color.DarkGray, dark.contentDisabled)
        assertEquals(Color(0xFFBB86FC), dark.accent)
        assertEquals(Color(0xFFBB86FC).copy(alpha = 0.16f), dark.accentContainer)
        assertEquals(Color(0xFFD4B99D), dark.accentSecondary)
        assertEquals(Color(0xFFF44336), dark.error)
        assertEquals(Color.White.copy(alpha = 0.1f), dark.gridLine)
        assertEquals(Color.White.copy(alpha = 0.5f), dark.axisLine)
    }

    @Test
    fun `given light palette when read then it is marked light and has a light background`() {
        val light = CalculatorPalettes.Light

        assertFalse(light.isDark)
        assertTrue(light.background.luminance() > LIGHT_BACKGROUND_ABOVE)
    }

    private fun assertContrast(colors: CalculatorColors, foreground: Color, background: Color, minimum: Float) {
        val ratio = contrast(foreground.compositeOver(background), background)
        val palette = if (colors.isDark) "escura" else "clara"
        assertTrue("paleta $palette: $foreground sobre $background = $ratio (mínimo $minimum)", ratio >= minimum)
    }

    private fun contrast(first: Color, second: Color): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        return (lighter + RELATIVE_LUMINANCE_OFFSET) / (darker + RELATIVE_LUMINANCE_OFFSET)
    }

    private companion object {
        const val NORMAL_TEXT = 4.5f
        const val LARGE_TEXT_AND_GRAPHICS = 3f
        const val RELATIVE_LUMINANCE_OFFSET = 0.05f
        const val LIGHT_BACKGROUND_ABOVE = 0.5f
    }
}
