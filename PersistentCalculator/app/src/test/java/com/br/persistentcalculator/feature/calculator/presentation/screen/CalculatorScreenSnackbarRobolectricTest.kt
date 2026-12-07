package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.testing.FakeOperationRepository
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.repository.FakeCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.viewmodel.CalculatorViewModel
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class CalculatorScreenSnackbarRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setScreen(operations: FakeOperationRepository) {
        val viewModel = CalculatorViewModel(
            SavedStateHandle(),
            ExpressionEngine(),
            ExpressionEditor(),
            FakeCalculatorPreferencesRepository(),
            operations,
            InMemorySessionOperationLog(),
            Dispatchers.Main,
        )
        composeRule.setContent {
            PersistentCalculatorTheme {
                CalculatorScreen(onNavigateToHistory = {}, onNavigateToGraph = {}, onToggleTheme = {}, viewModel = viewModel)
            }
        }
    }

    private fun typeTwoPlusThreeEquals() {
        listOf(SemanticsTags.KEY_DIGIT_PREFIX + 2, SemanticsTags.KEY_PLUS, SemanticsTags.KEY_DIGIT_PREFIX + 3, SemanticsTags.KEY_EQUALS)
            .forEach { composeRule.onNodeWithTag(it).performClick() }
    }

    @Test
    fun `given save failure when equals is pressed then a snackbar explains it and the result stays`() {
        setScreen(FakeOperationRepository().apply { failOnRecord = true })

        typeTwoPlusThreeEquals()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Couldn't save this calculation to history")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Couldn't save this calculation to history").assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("5")
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given save failure in portuguese when equals is pressed then the snackbar is translated`() {
        setScreen(FakeOperationRepository().apply { failOnRecord = true })

        typeTwoPlusThreeEquals()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Não foi possível salvar esta conta no histórico")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `given successful save when equals is pressed then no snackbar is shown`() {
        val operations = FakeOperationRepository()
        setScreen(operations)

        typeTwoPlusThreeEquals()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.waitForIdle() // faz o looper principal andar no Robolectric
            operations.recorded.isNotEmpty()
        }

        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("5")
        composeRule.onNodeWithText("Couldn't save this calculation to history").assertDoesNotExist()
    }
}
