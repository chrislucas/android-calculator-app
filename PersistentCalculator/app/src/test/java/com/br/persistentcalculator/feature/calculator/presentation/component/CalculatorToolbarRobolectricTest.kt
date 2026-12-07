package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.screen.CalculatorContent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Com o botão de tema (spec 13), a barra tem sete botões: todos com 48 dp e dentro da tela no aparelho de 360 dp. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
class CalculatorToolbarRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val buttons = listOf(
        SemanticsTags.TOOLBAR_HISTORY,
        SemanticsTags.TOOLBAR_GRAPH,
        SemanticsTags.THEME_TOGGLE,
        SemanticsTags.TOOLBAR_SCIENTIFIC,
        SemanticsTags.TOOLBAR_UNDO,
        SemanticsTags.TOOLBAR_REDO,
        SemanticsTags.KEY_BACKSPACE,
    )

    @Test
    fun `given the narrowest portrait phone when the toolbar is shown then every button keeps 48 dp on screen`() {
        composeRule.setContent {
            PersistentCalculatorTheme {
                CalculatorContent(uiState = CalculatorUiState.Ready("", ResultPreview.None, isResultShown = false), onEvent = {})
            }
        }
        val screenWidth = with(composeRule.density) { 360.dp.toPx() }

        buttons.forEach { tag ->
            val node = composeRule.onNodeWithTag(tag).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            val bounds = node.fetchSemanticsNode().boundsInRoot
            assertTrue("$tag fora da tela: $bounds", bounds.left >= 0f && bounds.right <= screenWidth + 0.5f)
        }
    }
}
