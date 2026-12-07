package com.br.persistentcalculator.feature.calculator

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.MainActivity
import com.br.persistentcalculator.core.ui.SemanticsTags
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Ponta a ponta com a Activity real, o Koin do app e o motor no dispatcher DEFAULT. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class CalculatorEndToEndRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun press(tags: List<String>) {
        tags.forEach { composeRule.onNodeWithTag(it).performClick() }
    }

    private fun digit(value: Int) = SemanticsTags.KEY_DIGIT_PREFIX + value

    @Test
    fun `given main activity when the M1 expression is typed and equals pressed then 66 is shown`() {
        composeRule.waitUntil {
            composeRule.onAllNodesWithTag(SemanticsTags.CALCULATOR_SCREEN).fetchSemanticsNodes().isNotEmpty()
        }

        // 2(3+4)×5−8÷2 com o botão ( ) inteligente: abre depois do 2 e fecha depois do 4.
        press(
            listOf(
                digit(2), SemanticsTags.KEY_PARENTHESIS, digit(3), SemanticsTags.KEY_PLUS, digit(4), SemanticsTags.KEY_PARENTHESIS,
                SemanticsTags.KEY_MULTIPLY, digit(5), SemanticsTags.KEY_MINUS, digit(8), SemanticsTags.KEY_DIVIDE, digit(2),
            ),
        )
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("2(3+4)×5−8÷2")
        press(listOf(SemanticsTags.KEY_EQUALS))

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag(SemanticsTags.DISPLAY_RESULT) and hasText("66")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("66")
    }
}
