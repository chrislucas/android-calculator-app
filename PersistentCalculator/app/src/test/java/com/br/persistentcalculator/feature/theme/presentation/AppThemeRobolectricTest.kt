package com.br.persistentcalculator.feature.theme.presentation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.reveal.ThemeIsDark
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.theme.presentation.event.ThemeUiEvent
import com.br.persistentcalculator.feature.theme.presentation.state.ThemeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tema na raiz do app (spec 13, R2.2, R3.2, R5). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class AppThemeRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<ThemeUiEvent>()
    private var toggle: (Offset) -> Unit = {}

    private fun show(uiState: ThemeUiState) {
        composeRule.setContent { AppThemeContent(uiState = uiState, onEvent = { events += it }, content = ::Content) }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Content(onToggleTheme: (Offset) -> Unit) {
        toggle = onToggleTheme
        Box(Modifier.fillMaxSize().testTag(CONTENT))
    }

    private fun appliedDark() = composeRule.onNodeWithTag(SemanticsTags.THEME_REVEAL_HOST).fetchSemanticsNode().config[ThemeIsDark]

    private fun lightStatusBarIcons(): Boolean {
        val window = composeRule.activity.window
        return WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }

    @Test
    fun `given preference not read when shown then nothing is drawn over the window background`() {
        show(ThemeUiState.Loading)

        composeRule.onNodeWithTag(CONTENT).assertDoesNotExist()
        composeRule.onNodeWithTag(SemanticsTags.THEME_REVEAL_HOST).assertDoesNotExist()
    }

    @Test
    fun `given nothing saved and light system when shown then the app is light`() {
        show(ThemeUiState.Ready(savedDarkTheme = null))

        assertFalse(appliedDark())
        composeRule.onNodeWithTag(CONTENT).assertExists()
    }

    @Test
    @Config(qualifiers = "+night")
    fun `given nothing saved and dark system when shown then the app is dark`() {
        show(ThemeUiState.Ready(savedDarkTheme = null))

        assertTrue(appliedDark())
    }

    @Test
    @Config(qualifiers = "+night")
    fun `given light saved and dark system when shown then the saved choice wins with dark bar icons`() {
        show(ThemeUiState.Ready(savedDarkTheme = false))

        assertFalse(appliedDark())
        assertTrue(lightStatusBarIcons())
    }

    @Test
    fun `given dark saved and light system when shown then the app is dark with light bar icons`() {
        show(ThemeUiState.Ready(savedDarkTheme = true))

        assertTrue(appliedDark())
        assertFalse(lightStatusBarIcons())
    }

    @Test
    @Config(qualifiers = "+night")
    fun `given theme from the system when toggled then the visible theme is sent`() {
        show(ThemeUiState.Ready(savedDarkTheme = null))

        composeRule.runOnIdle { toggle(Offset(10f, 10f)) }
        composeRule.waitForIdle()

        assertEquals(listOf(ThemeUiEvent.Toggled(isDarkThemeVisible = true)), events)
    }

    private companion object {
        const val CONTENT = "app_theme_content"
    }
}
