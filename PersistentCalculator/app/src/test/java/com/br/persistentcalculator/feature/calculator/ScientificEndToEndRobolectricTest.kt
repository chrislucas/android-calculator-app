package com.br.persistentcalculator.feature.calculator

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.MainActivity
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.domain.editor.ScientificKeyId
import com.br.persistentcalculator.feature.calculator.presentation.component.scientificKeyTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Ponta a ponta do modo científico com a Activity real, o Koin do app e o DataStore em arquivo. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class ScientificEndToEndRobolectricTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun press(vararg tags: String) {
        tags.forEach { composeRule.onNodeWithTag(it).performClick() }
    }

    private fun waitFor(tag: String, text: String? = null) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            val matcher = if (text == null) hasTestTag(tag) else hasTestTag(tag) and hasText(text)
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun digit(value: Int) = SemanticsTags.KEY_DIGIT_PREFIX + value

    @Test
    fun `given main activity when panel is opened and sin of 30 is computed then 0_5 is shown and preferences survive a relaunch`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(SemanticsTags.TOOLBAR_SCIENTIFIC)
            press(SemanticsTags.TOOLBAR_SCIENTIFIC)
            waitFor(scientificKeyTag(ScientificKeyId.SIN))
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_ANGLE_MODE).assertTextEquals("DEG")

            press(scientificKeyTag(ScientificKeyId.SIN), digit(3), digit(0), SemanticsTags.KEY_PARENTHESIS)
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("sin(30)")
            press(SemanticsTags.KEY_EQUALS)

            waitFor(SemanticsTags.DISPLAY_RESULT, "0.5")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            // Painel aberto e DEG vêm do DataStore, não do estado salvo da Activity anterior.
            waitFor(scientificKeyTag(ScientificKeyId.SIN))
            composeRule.onNodeWithTag(SemanticsTags.SCIENTIFIC_PANEL).assertIsDisplayed()
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_ANGLE_MODE).assertTextEquals("DEG")
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("0")

            // RAD também persiste.
            press(SemanticsTags.KEY_ANGLE_MODE)
            waitFor(SemanticsTags.DISPLAY_ANGLE_MODE, "RAD")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(SemanticsTags.DISPLAY_ANGLE_MODE, "RAD")
        }
    }
}
