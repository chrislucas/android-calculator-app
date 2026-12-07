package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import com.br.persistentcalculator.feature.calculator.presentation.state.TapeEntryUi
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Teclas no retrato estreito com o painel científico aberto: altura das linhas e rótulos inteiros. `NATIVE`: sem ele, o
 * Robolectric mede todo texto com a mesma altura, qualquer que seja a fonte, e o transbordamento não aparece.
 *
 * `h819dp` é o celular de 411 × 891 dp do emulador menos as barras do sistema, onde as teclas ficavam com 36 dp e o texto
 * era cortado.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalculatorKeyFitRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun showScientific(tapeSize: Int = 3) {
        composeRule.setContent {
            PersistentCalculatorTheme {
                CalculatorContent(
                    uiState = CalculatorUiState.Ready(
                        expression = "7",
                        preview = ResultPreview.None,
                        isResultShown = false,
                        isScientificPanelVisible = true,
                        canUndo = false,
                        canRedo = false,
                        tape = (1L..tapeSize).map { TapeEntryUi(it, "$it+1", BigDecimal(it + 1)) },
                    ),
                    onEvent = {},
                )
            }
        }
    }

    private fun SemanticsNode.tag(): String = config.getOrNull(SemanticsProperties.TestTag).orEmpty()

    private fun keys(): List<SemanticsNode> = composeRule.onAllNodes(
        SemanticsMatcher("tecla") { it.tag().startsWith(KEY_TAG_PREFIX) && it.tag() != SemanticsTags.KEY_BACKSPACE },
        useUnmergedTree = true,
    ).fetchSemanticsNodes()

    private fun heightDp(node: SemanticsNode): Float = node.size.height / composeRule.density.density

    private fun SemanticsNode.isLabelClipped(): Boolean = (children.ifEmpty { listOf(this) }).any { label ->
        val layouts = mutableListOf<TextLayoutResult>()
        label.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)?.let { }
        layouts.any { it.didOverflowHeight || it.didOverflowWidth }
    }

    private fun assertNoLabelClipped() {
        val clipped = keys().filter { it.isLabelClipped() }.map { it.tag() }
        assertTrue("rótulos cortados: $clipped", clipped.isEmpty())
    }

    private fun isTapeCollapsed() = composeRule.onAllNodes(hasTestTag(SemanticsTags.SESSION_TAPE_TOGGLE)).fetchSemanticsNodes().isNotEmpty()

    @Test
    @Config(qualifiers = "w411dp-h819dp")
    fun `given a phone with the panel open and a tape when shown then the tape collapses and every key is 48 dp with its whole label`() {
        showScientific()

        assertTrue(isTapeCollapsed())
        assertEquals(KEY_COUNT, keys().size)
        keys().forEach { assertTrue("${it.tag()}: ${heightDp(it)} dp", heightDp(it) >= MIN_KEY_HEIGHT_DP) }
        assertNoLabelClipped()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `given a tall phone with the panel open when shown then the tape stays open and every key is 48 dp with its whole label`() {
        showScientific()

        assertTrue(!isTapeCollapsed())
        keys().forEach { assertTrue("${it.tag()}: ${heightDp(it)} dp", heightDp(it) >= MIN_KEY_HEIGHT_DP) }
        assertNoLabelClipped()
    }

    @Test
    @Config(qualifiers = "w360dp-h560dp")
    fun `given a short screen with the panel open when shown then both keyboards share the height and no label is clipped`() {
        showScientific()

        val heights = keys().map { heightDp(it) }
        // Linhas vizinhas diferem de até 1 px no arredondamento para pixels.
        assertTrue("alturas das teclas: ${heights.distinct()}", heights.max() - heights.min() <= ONE_PIXEL_DP)
        assertNoLabelClipped()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp", fontScale = 2.0f)
    fun `given 200 percent font with the panel open when shown then no label is clipped`() {
        showScientific(tapeSize = 0)

        assertNoLabelClipped()
    }

    private companion object {
        const val KEY_TAG_PREFIX = "calculator_key_"
        const val MIN_KEY_HEIGHT_DP = 48f
        const val ONE_PIXEL_DP = 1f

        /** 20 do teclado básico e 16 do painel (2nd, modo de ângulo e 14 funções); o apagar da barra fica de fora. */
        const val KEY_COUNT = 36
    }
}
