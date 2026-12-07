package com.br.persistentcalculator.feature.calculator

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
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

/** Ponta a ponta da sessão (spec 06): Activity real, Koin do app (fita `single`) e banco em memória. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class SessionEndToEndRobolectricTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CalculatorDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    private val isTapeEntry = SemanticsMatcher("linha da fita") { node ->
        node.config.getOrElseNullable(SemanticsProperties.TestTag) { null }?.startsWith(SemanticsTags.SESSION_TAPE_ENTRY_PREFIX) == true
    }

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

    private fun storedCount() = runBlocking { database.operationDao().observeAll().first() }.size

    /** Linhas compostas da fita, de cima para baixo (a `LazyColumn` só compõe as visíveis). */
    private fun visibleTapeTexts(): List<String> = composeRule.onAllNodes(isTapeEntry, useUnmergedTree = true).fetchSemanticsNodes()
        .map { node -> node.config[SemanticsProperties.Text].joinToString { it.text } }

    /** Espera a gravação e a linha nova embaixo da fita (a prévia ao vivo mostra o valor antes de o `=` terminar). */
    private fun waitForNewestTapeEntry(count: Int, text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.waitForIdle()
            storedCount() == count && visibleTapeTexts().lastOrNull() == text
        }
    }

    @Test
    fun `given three calculations when made then they appear on the tape and undo returns to the expression before equals`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodes(hasTestTag(digit(2))).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_UNDO).assertIsNotEnabled()

            press(digit(2), SemanticsTags.KEY_PLUS, digit(3), SemanticsTags.KEY_EQUALS)
            waitForNewestTapeEntry(1, "2+3 = 5")
            composeRule.waitForShownResult("5")
            press(digit(4), SemanticsTags.KEY_MULTIPLY, digit(5), SemanticsTags.KEY_EQUALS)
            waitForNewestTapeEntry(2, "4×5 = 20")
            composeRule.waitForShownResult("20")
            press(digit(1), SemanticsTags.KEY_PLUS, digit(1), SemanticsTags.KEY_EQUALS)
            waitForNewestTapeEntry(3, "1+1 = 2")
            composeRule.waitForShownResult("2")

            press(SemanticsTags.TOOLBAR_UNDO)
            composeRule.waitForIdle()

            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("1+1")
            assertEquals(3, storedCount())
            // A primeira conta continua na fita, acima: rolando até o topo ela aparece.
            composeRule.onNodeWithTag(SemanticsTags.SESSION_TAPE_LIST).performScrollToIndex(0)
            assertEquals("2+3 = 5", visibleTapeTexts().first())
        }
    }
}
