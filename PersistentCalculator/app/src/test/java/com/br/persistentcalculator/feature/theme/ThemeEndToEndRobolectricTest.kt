package com.br.persistentcalculator.feature.theme

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.MainActivity
import com.br.persistentcalculator.core.designsystem.reveal.ThemeIsDark
import com.br.persistentcalculator.core.ui.SemanticsTags
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config

/**
 * Ponta a ponta do tema (spec 13, R2.3, R3.3): Activity real, Koin e DataStore do app. No Robolectric não há superfície
 * de hardware para a foto, então a troca acontece sem o círculo (caminho previsto no design).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class ThemeEndToEndRobolectricTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun waitFor(condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.waitForIdle()
            condition()
        }
    }

    private fun exists(tag: String) = composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun appliedDark() = composeRule.onNodeWithTag(SemanticsTags.THEME_REVEAL_HOST).fetchSemanticsNode().config[ThemeIsDark]

    private fun savedDark(): Boolean? = runBlocking {
        GlobalContext.get().get<DataStore<Preferences>>().data.first()[booleanPreferencesKey("theme_is_dark")]
    }

    private fun toggleTheme() {
        waitFor { exists(SemanticsTags.THEME_TOGGLE) }
        composeRule.onNodeWithTag(SemanticsTags.THEME_TOGGLE).performClick()
    }

    @Test
    fun `given light system and nothing saved when the toggle is tapped then the app turns dark and saves it`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor { exists(SemanticsTags.CALCULATOR_SCREEN) }
            assertFalse(appliedDark())
            assertNull(savedDark())

            toggleTheme()

            waitFor { appliedDark() }
            waitFor { savedDark() == true }
        }
    }

    @Test
    fun `given dark chosen when the activity is recreated then it stays dark`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            toggleTheme()
            waitFor { savedDark() == true }

            scenario.recreate()

            waitFor { exists(SemanticsTags.CALCULATOR_SCREEN) }
            assertTrue(appliedDark())
        }
    }

    @Test
    fun `given dark chosen when the app is opened again then the saved choice is read from disk`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            toggleTheme()
            waitFor { savedDark() == true }
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor { exists(SemanticsTags.CALCULATOR_SCREEN) }
            assertTrue(appliedDark())
        }
    }

    @Test
    fun `given dark chosen when history and graphs are opened then they use the same theme`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            toggleTheme()
            waitFor { appliedDark() }

            composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_HISTORY).performClick()
            waitFor { exists(SemanticsTags.HISTORY_SCREEN) }
            assertTrue(appliedDark())

            composeRule.onNodeWithTag(SemanticsTags.HISTORY_BACK).performClick()
            waitFor { exists(SemanticsTags.CALCULATOR_SCREEN) }
            composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_GRAPH).performClick()
            waitFor { exists(SemanticsTags.GRAPH_SCREEN) }
            assertTrue(appliedDark())
        }
    }

    @Test
    fun `given dark chosen when toggled again then it turns light and saves false`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            toggleTheme()
            waitFor { appliedDark() }

            toggleTheme()

            waitFor { !appliedDark() }
            waitFor { savedDark() == false }
            assertEquals(false, savedDark())
        }
    }
}
