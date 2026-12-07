package com.br.persistentcalculator.feature.calculator

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module
import org.robolectric.annotation.Config

/** Ponta a ponta da gravação: Activity real, Koin do app e o banco trocado por um em memória. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class OperationEndToEndRobolectricTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CalculatorDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    @Before
    fun overrideDatabase() {
        // Antes da Activity: o `single<CalculatorDatabase>` do app ainda não foi criado.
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

    private fun storedRows() = runBlocking { database.operationDao().observeAll().first() }.sortedBy { it.timestamp }

    /** Espera a gravação, não o texto: a prévia ao vivo já mostra o valor antes de o `=` terminar. */
    private fun waitForStoredRows(count: Int) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.waitForIdle() // faz o looper principal andar no Robolectric
            storedRows().size == count
        }
    }

    @Test
    fun `given main activity when 2 plus 3 equals and times 4 equals then two operations are stored as parent and child`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodes(hasTestTag(digit(2))).fetchSemanticsNodes().isNotEmpty()
            }

            press(digit(2), SemanticsTags.KEY_PLUS, digit(3), SemanticsTags.KEY_EQUALS)
            waitForStoredRows(1)
            composeRule.waitForShownResult("5")
            press(SemanticsTags.KEY_MULTIPLY, digit(4), SemanticsTags.KEY_EQUALS)
            waitForStoredRows(2)

            composeRule.onNodeWithTag(SemanticsTags.DISPLAY_RESULT).assertTextEquals("20")
            val rows = storedRows()
            assertEquals(listOf("2+3", "5×4"), rows.map { it.expression })
            assertEquals(listOf("2 3 +", "5 4 ×"), rows.map { it.postfix })
            assertNull(rows[0].parentId)
            assertEquals(rows[0].id, rows[1].parentId)
            assertEquals(listOf("DEG", "DEG"), rows.map { it.angleMode })
        }
    }
}
