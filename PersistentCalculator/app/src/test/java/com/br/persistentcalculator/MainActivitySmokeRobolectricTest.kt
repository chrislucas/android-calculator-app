package com.br.persistentcalculator

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.ui.SemanticsTags
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class MainActivitySmokeRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `given app launch when main activity starts then calculator screen is shown`() {
        composeRule.waitUntil {
            composeRule.onAllNodesWithTag(SemanticsTags.CALCULATOR_SCREEN).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(SemanticsTags.CALCULATOR_SCREEN).assertIsDisplayed()
    }
}
