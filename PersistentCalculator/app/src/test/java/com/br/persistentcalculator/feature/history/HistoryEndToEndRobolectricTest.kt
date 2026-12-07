package com.br.persistentcalculator.feature.history

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.MainActivity
import com.br.persistentcalculator.core.database.CalculatorDatabase
import com.br.persistentcalculator.core.testing.waitForShownResult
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

/** Ponta a ponta do histórico (spec 07): Activity real, Koin do app e o banco trocado por um em memória. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class HistoryEndToEndRobolectricTest {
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

    private fun press(vararg tags: String) {
        tags.forEach { composeRule.onNodeWithTag(it).performClick() }
    }

    private fun digit(value: Int) = SemanticsTags.KEY_DIGIT_PREFIX + value

    private fun storedIds() = runBlocking { database.operationDao().observeAll().first() }.map { it.id }

    private fun waitFor(condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.waitForIdle()
            condition()
        }
    }

    private fun exists(tag: String) = composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** Abre a calculadora, faz `2 + 3 =` (gravado) e devolve o id da operação. */
    private fun recordTwoPlusThree(): String {
        waitFor { exists(digit(2)) }
        press(digit(2), SemanticsTags.KEY_PLUS, digit(3), SemanticsTags.KEY_EQUALS)
        waitFor { storedIds().size == 1 }
        composeRule.waitForShownResult("5")
        return storedIds().single()
    }

    private fun openHistory(itemId: String) {
        press(SemanticsTags.TOOLBAR_HISTORY)
        waitFor { exists(SemanticsTags.HISTORY_ITEM_PREFIX + itemId) }
    }

    @Test
    fun `given expression in progress when history is opened and closed then the item is listed and the expression is kept`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val id = recordTwoPlusThree()
            press(SemanticsTags.KEY_MULTIPLY, digit(4))
            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("5×4")

            openHistory(id)
            composeRule.onNodeWithText("2+3").assertExists()
            composeRule.onNodeWithText("= 5").assertExists()
            press(SemanticsTags.HISTORY_BACK)
            waitFor { exists(SemanticsTags.DISPLAY_EXPRESSION) }

            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("5×4")
        }
    }

    @Test
    fun `given item swiped when undone then it stays and when the snackbar times out then it leaves the database`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val id = recordTwoPlusThree()
            openHistory(id)

            composeRule.onNodeWithTag(SemanticsTags.HISTORY_ITEM_PREFIX + id).performTouchInput { swipeLeft() }
            waitFor { composeRule.onAllNodes(hasText("Undo")).fetchSemanticsNodes().isNotEmpty() }
            assertEquals(listOf(id), storedIds())
            composeRule.onNodeWithText("Undo").performClick()
            waitFor { exists(SemanticsTags.HISTORY_ITEM_PREFIX + id) }
            assertEquals(listOf(id), storedIds())

            composeRule.onNodeWithTag(SemanticsTags.HISTORY_ITEM_PREFIX + id).performTouchInput { swipeLeft() }
            composeRule.mainClock.advanceTimeBy(10_000L)
            waitFor { storedIds().isEmpty() }

            waitFor { exists(SemanticsTags.HISTORY_EMPTY) }
        }
    }

    @Test
    fun `given confirmed clear all when back on the calculator then database and session tape are empty`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val id = recordTwoPlusThree()
            waitFor { exists(SemanticsTags.SESSION_TAPE) }
            openHistory(id)

            press(SemanticsTags.HISTORY_MENU, SemanticsTags.HISTORY_CLEAR, SemanticsTags.HISTORY_CLEAR_CONFIRM)
            waitFor { exists(SemanticsTags.HISTORY_EMPTY) }
            press(SemanticsTags.HISTORY_BACK)
            waitFor { exists(SemanticsTags.DISPLAY_EXPRESSION) }

            assertEquals(emptyList<String>(), storedIds())
            composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE).assertDoesNotExist()
        }
    }

    private fun copyResultFromDetail(): String? {
        val id = recordTwoPlusThree()
        openHistory(id)
        press(SemanticsTags.HISTORY_ITEM_PREFIX + id)
        waitFor { exists(SemanticsTags.HISTORY_DETAIL_COPY) }
        press(SemanticsTags.HISTORY_DETAIL_COPY)
        composeRule.waitForIdle()
        val clipboard = ApplicationProvider.getApplicationContext<Context>().getSystemService(ClipboardManager::class.java)
        return clipboard.primaryClip?.getItemAt(0)?.text?.toString()
    }

    @Test
    fun `given android 13 or newer when the result is copied then it is on the clipboard without our snackbar`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            assertEquals("5", copyResultFromDetail())
            composeRule.onNodeWithText("Result copied").assertDoesNotExist()
        }
    }

    @Test
    @Config(sdk = [32])
    fun `given android 12L when the result is copied then a snackbar confirms it`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            assertEquals("5", copyResultFromDetail())
            waitFor { composeRule.onAllNodes(hasText("Result copied")).fetchSemanticsNodes().isNotEmpty() }
        }
    }
}
