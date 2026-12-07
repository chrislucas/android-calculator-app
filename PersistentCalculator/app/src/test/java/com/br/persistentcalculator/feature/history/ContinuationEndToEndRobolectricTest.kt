package com.br.persistentcalculator.feature.history

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.MainActivity
import com.br.persistentcalculator.core.database.CalculatorDatabase
import com.br.persistentcalculator.core.operation.data.local.OperationEntity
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

/** Ponta a ponta das cadeias (spec 08): Activity real, Koin do app e o banco trocado por um em memória. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class ContinuationEndToEndRobolectricTest {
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

    private fun display() = composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION)

    /** `2 + 3 =` na calculadora; devolve o id gravado. */
    private fun recordTwoPlusThree(): String {
        press(digit(2), SemanticsTags.KEY_PLUS, digit(3), SemanticsTags.KEY_EQUALS)
        waitFor { stored().size == 1 }
        composeRule.waitForShownResult("5")
        return stored().single().id
    }

    /** Histórico → item → ação do detalhe; espera a calculadora voltar. */
    private fun fromHistoryDetail(operationId: String, actionTag: String) {
        press(SemanticsTags.TOOLBAR_HISTORY, SemanticsTags.HISTORY_ITEM_PREFIX + operationId, actionTag)
    }

    @Test
    fun `given saved operation when continued from result and calculated then the new one is its child and the chain shows it`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val parentId = recordTwoPlusThree()
            press(SemanticsTags.KEY_CLEAR)

            fromHistoryDetail(parentId, SemanticsTags.HISTORY_DETAIL_CONTINUE)
            waitFor { exists(SemanticsTags.KEY_MULTIPLY) }
            press(SemanticsTags.KEY_MULTIPLY, digit(4))
            composeRule.onNodeWithTag(SemanticsTags.CONTINUATION_BANNER).assertExists()
            press(SemanticsTags.KEY_EQUALS)
            waitFor { stored().size == 2 }
            val child = stored().first()

            assertEquals("5×4" to parentId, child.expression to child.parentId)
            fromHistoryDetail(child.id, SemanticsTags.HISTORY_DETAIL_LINEAGE)
            waitFor { exists(SemanticsTags.LINEAGE_NODE_PREFIX + parentId) }
            composeRule.onNodeWithText("2+3").assertExists()
            composeRule.onNodeWithTag(SemanticsTags.LINEAGE_CURRENT).assertExists()
        }
    }

    @Test
    fun `given saved operation when its expression is edited and calculated then the new one is its child`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val parentId = recordTwoPlusThree()

            fromHistoryDetail(parentId, SemanticsTags.HISTORY_DETAIL_EDIT)
            waitFor { exists(SemanticsTags.CONTINUATION_BANNER) }
            display().assertTextEquals("2+3")
            press(SemanticsTags.KEY_PLUS, digit(1), SemanticsTags.KEY_EQUALS)
            waitFor { stored().size == 2 }

            assertEquals("2+3+1" to parentId, stored().first().let { it.expression to it.parentId })
        }
    }

    @Test
    fun `given continuation being edited when the activity is recreated then the argument is not applied again`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val parentId = recordTwoPlusThree()
            fromHistoryDetail(parentId, SemanticsTags.HISTORY_DETAIL_EDIT)
            waitFor { exists(SemanticsTags.CONTINUATION_BANNER) }
            press(SemanticsTags.KEY_PLUS, digit(1))

            scenario.recreate()
            waitFor { exists(SemanticsTags.CONTINUATION_BANNER) }

            display().assertTextEquals("2+3+1")
        }
    }

    @Test
    fun `given continuation when the link is discarded then the next equals records a root`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val parentId = recordTwoPlusThree()
            fromHistoryDetail(parentId, SemanticsTags.HISTORY_DETAIL_EDIT)

            press(SemanticsTags.CONTINUATION_DISCARD)
            waitFor { !exists(SemanticsTags.CONTINUATION_BANNER) }
            press(SemanticsTags.KEY_EQUALS)
            waitFor { stored().size == 2 }

            assertEquals(null, stored().first().parentId)
        }
    }
}
