package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Alternador de tema da barra (spec 13, R3.1, R6.1). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class ThemeToggleButtonRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val centers = mutableListOf<Offset>()

    private fun show(isDarkTheme: Boolean) {
        composeRule.setContent {
            PersistentCalculatorTheme(darkTheme = isDarkTheme) {
                Box(Modifier.fillMaxSize().padding(start = 40.dp, top = 100.dp)) {
                    ThemeToggleButton(isDarkTheme = CalculatorTheme.colors.isDark, onToggle = { centers += it })
                }
            }
        }
    }

    private fun config() = composeRule.onNodeWithTag(SemanticsTags.THEME_TOGGLE).fetchSemanticsNode().config

    @Test
    fun `given dark theme when read by a screen reader then it is a switch named dark theme and on`() {
        show(isDarkTheme = true)

        assertEquals(Role.Switch, config()[SemanticsProperties.Role])
        assertEquals(listOf("Dark theme"), config()[SemanticsProperties.ContentDescription])
        assertEquals("On", config()[SemanticsProperties.StateDescription])
        assertEquals(ToggleableState.On, config()[SemanticsProperties.ToggleableState])
        assertEquals("switch theme", config()[SemanticsActions.OnClick].label)
    }

    @Test
    fun `given light theme when read by a screen reader then the switch is off`() {
        show(isDarkTheme = false)

        assertEquals("Off", config()[SemanticsProperties.StateDescription])
        assertEquals(ToggleableState.Off, config()[SemanticsProperties.ToggleableState])
    }

    @Test
    @Config(qualifiers = "pt-rBR")
    fun `given portuguese and dark theme when read then it says tema escuro ativado`() {
        show(isDarkTheme = true)

        assertEquals(listOf("Tema escuro"), config()[SemanticsProperties.ContentDescription])
        assertEquals("Ativado", config()[SemanticsProperties.StateDescription])
        assertEquals("trocar o tema", config()[SemanticsActions.OnClick].label)
    }

    @Test
    fun `given the button when measured then the touch target is at least 48 dp`() {
        show(isDarkTheme = false)

        composeRule.onNodeWithTag(SemanticsTags.THEME_TOGGLE).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `given the button when tapped then the callback receives its center in root coordinates`() {
        show(isDarkTheme = false)
        val bounds = composeRule.onNodeWithTag(SemanticsTags.THEME_TOGGLE).fetchSemanticsNode().boundsInRoot

        composeRule.onNodeWithTag(SemanticsTags.THEME_TOGGLE).performClick()

        assertEquals(1, centers.size)
        assertEquals(bounds.center.x, centers.single().x, 0.5f)
        assertEquals(bounds.center.y, centers.single().y, 0.5f)
    }
}
