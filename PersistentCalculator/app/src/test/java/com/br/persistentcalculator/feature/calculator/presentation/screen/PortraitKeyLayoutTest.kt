package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortraitKeyLayoutTest {
    private val toolbarAndDivider = PortraitKeyLayout.TOOLBAR_AND_DIVIDER
    private val panelBlock = PortraitKeyLayout.PANEL_HEIGHT + PortraitKeyLayout.PANEL_BOTTOM_MARGIN

    /** Altura de cada uma das 5 linhas do teclado básico (4 espaços de 16 dp). */
    private fun keyboardRow(keyboard: Dp) = (keyboard - 64.dp) / 5

    /** Altura de cada uma das 4 linhas do painel (3 espaços de 8 dp). */
    private fun panelRow(panel: Dp) = (panel - 24.dp) / 4

    private fun display(available: Dp, sizes: PortraitKeySizes) = available - toolbarAndDivider - sizes.panel -
        PortraitKeyLayout.PANEL_BOTTOM_MARGIN - sizes.keyboard

    @Test
    fun `given the panel closed when sized then the keyboard takes two thirds of the space below the toolbar`() {
        val sizes = PortraitKeyLayout.sizes(700.dp, isPanelVisible = false)

        assertEquals(((700.dp - toolbarAndDivider) * 2 / 3).value, sizes.keyboard.value, TOLERANCE)
    }

    @Test
    fun `given a tall screen with the panel open when sized then the keyboard keeps two thirds and rows above 48 dp`() {
        val available = 1200.dp
        val sizes = PortraitKeyLayout.sizes(available, isPanelVisible = true)

        assertEquals(((available - toolbarAndDivider - panelBlock) * 2 / 3).value, sizes.keyboard.value, TOLERANCE)
        assertEquals(PortraitKeyLayout.PANEL_HEIGHT, sizes.panel)
        assertTrue(keyboardRow(sizes.keyboard) > 48.dp)
    }

    @Test
    fun `given a phone with the panel open when sized then keys get 48 dp rows and the display keeps its minimum`() {
        // 411 × 891 dp com as barras do sistema (~72 dp) e a fita recolhida: sobram ~739 dp abaixo da fita.
        listOf(739.dp, PortraitKeyLayout.MIN_HEIGHT_WITH_PANEL).forEach { available ->
            val sizes = PortraitKeyLayout.sizes(available, isPanelVisible = true)

            assertTrue("$available: ${keyboardRow(sizes.keyboard)}", keyboardRow(sizes.keyboard) >= 48.dp)
            assertEquals(48.dp, panelRow(sizes.panel))
            assertTrue(
                "$available: ${display(available, sizes)}",
                display(available, sizes).value >= PortraitKeyLayout.DISPLAY_MIN.value - TOLERANCE,
            )
        }
    }

    @Test
    fun `given less height than the minimum with the panel open when sized then both keyboards shrink to the same row height`() {
        listOf(PortraitKeyLayout.MIN_HEIGHT_WITH_PANEL - 1.dp, 600.dp, 480.dp, 380.dp).forEach { available ->
            val sizes = PortraitKeyLayout.sizes(available, isPanelVisible = true)

            assertEquals("$available", panelRow(sizes.panel).value, keyboardRow(sizes.keyboard).value, TOLERANCE)
            assertTrue("$available", keyboardRow(sizes.keyboard) < 48.dp)
            assertTrue("$available: o visor ficou com ${display(available, sizes)}", display(available, sizes).value >= 64f - TOLERANCE)
        }
    }

    @Test
    fun `given a short screen when sized then the display yields before rows drop below 36 dp`() {
        // 360 × 560 dp com a fita recolhida: 480 dp abaixo da fita.
        val sizes = PortraitKeyLayout.sizes(480.dp, isPanelVisible = true)

        assertTrue(keyboardRow(sizes.keyboard) > (480.dp - toolbarAndDivider - PortraitKeyLayout.DISPLAY_MIN - 104.dp) / 9)
        assertTrue(keyboardRow(sizes.keyboard) <= 36.dp)
    }

    @Test
    fun `given no height at all when sized then sizes are never negative`() {
        val sizes = PortraitKeyLayout.sizes(0.dp, isPanelVisible = true)

        assertTrue(sizes.panel >= 0.dp && sizes.keyboard >= 0.dp)
    }

    private companion object {
        /** Contas em `Float`: 64 dp pode sair 63,99998 dp. */
        const val TOLERANCE = 0.01f
    }
}
