package com.br.persistentcalculator.feature.calculator

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.MainActivity
import com.br.persistentcalculator.core.database.CalculatorDatabase
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.operation.data.local.OperationEntity
import com.br.persistentcalculator.core.ui.SemanticsTags
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module
import org.robolectric.annotation.Config

/** Ponta a ponta dos agrupadores (spec 09): Activity real, Koin do app e o banco trocado por um em memória. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class GroupingEndToEndRobolectricTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CalculatorDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    @Before
    fun overrideDatabase() {
        loadKoinModules(module { single { database } })
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun stored(): List<OperationEntity> = runBlocking { database.operationDao().observeAll().first() }

    private fun exists(tag: String) = composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun waitFor(condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.waitForIdle()
            condition()
        }
    }

    private fun press(vararg tags: String) {
        tags.forEach { tag ->
            waitFor { exists(tag) }
            composeRule.onNodeWithTag(tag).performClick()
        }
    }

    private fun digit(value: Int) = SemanticsTags.KEY_DIGIT_PREFIX + value

    /** Toque longo no `( )` e a opção do menu. */
    private fun openFromMenu(kind: GroupingKind) {
        composeRule.onNodeWithTag(SemanticsTags.KEY_PARENTHESIS).performTouchInput { longClick() }
        press(SemanticsTags.KEY_OPEN_GROUP_PREFIX + kind.name)
    }

    @Test
    fun `given open parenthesis and bracket when typed then ghosts close them and equals records the full expression shown in history`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            press(digit(2), SemanticsTags.KEY_MULTIPLY, SemanticsTags.KEY_PARENTHESIS, digit(3), SemanticsTags.KEY_PLUS)
            openFromMenu(GroupingKind.BRACKET)
            press(digit(4), SemanticsTags.KEY_MINUS, digit(1))
            waitFor { exists(SemanticsTags.DISPLAY_GHOST_CLOSINGS) }

            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("2×(3+[4−1")
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_GHOST_CLOSINGS).assertTextEquals("])")
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("12")

            press(SemanticsTags.KEY_EQUALS)
            waitFor { stored().size == 1 }
            val operation = stored().single()
            assertEquals("2×(3+[4−1])" to "12", operation.expression to operation.result)
            waitFor { !exists(SemanticsTags.DISPLAY_GHOST_CLOSINGS) }
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("2×(3+[4−1])")

            press(SemanticsTags.TOOLBAR_HISTORY)
            waitFor { exists(SemanticsTags.HISTORY_ITEM_PREFIX + operation.id) }
            composeRule.onNodeWithTag(SemanticsTags.HISTORY_ITEM_PREFIX + operation.id).assert(hasText("2×(3+[4−1])", substring = true))
        }
    }

    @Test
    fun `given brace opened from the menu when the smart key is pressed then it closes with a brace`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor { exists(SemanticsTags.KEY_PARENTHESIS) }
            openFromMenu(GroupingKind.BRACE)
            press(digit(1), SemanticsTags.KEY_PLUS, digit(1), SemanticsTags.KEY_PARENTHESIS)

            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("{1+1}")
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("2")
        }
    }
}
