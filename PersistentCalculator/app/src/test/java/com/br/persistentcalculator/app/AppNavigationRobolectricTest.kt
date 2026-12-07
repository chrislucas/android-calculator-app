package com.br.persistentcalculator.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.database.CalculatorDatabase
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.core.navigation.GraphRoute
import com.br.persistentcalculator.core.navigation.HistoryRoute
import com.br.persistentcalculator.core.navigation.OperationLineageRoute
import com.br.persistentcalculator.core.operation.data.operationEntity
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.presentation.component.PlotSegmentCount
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

/** Regras de pilha do `AppNavHost` (spec 08, R1.5 e design): app real, Koin do app e banco em memória. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class AppNavigationRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), CalculatorDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    private lateinit var navController: NavHostController

    @Before
    fun setUp() {
        loadKoinModules(module { single { database } })
        // root ← (a, b, c): três ramos, do mais antigo para o mais novo; a ← grandchild.
        runBlocking {
            database.operationDao().insert(operationEntity("root", timestamp = 1))
            listOf("a", "b", "c").forEachIndexed { index, id ->
                database.operationDao().insert(operationEntity(id, parentId = "root", timestamp = 10L + index))
            }
            database.operationDao().insert(operationEntity("grandchild", parentId = "a", timestamp = 20))
        }
        composeRule.setContent {
            navController = rememberNavController()
            PersistentCalculatorTheme { AppNavHost(navController = navController) }
        }
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun waitFor(tag: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) { composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun click(tag: String) {
        waitFor(tag)
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.waitForIdle()
    }

    private fun navigate(route: Any) {
        composeRule.runOnIdle { navController.navigate(route) }
        composeRule.waitForIdle()
    }

    /** Pilha visível, de baixo para cima: `Calculator`, `History`, `Lineage(id)`. */
    private fun stack(): List<String> = navController.currentBackStack.value.mapNotNull { entry ->
        when {
            entry.destination.hasRoute<CalculatorRoute>() -> "Calculator"
            entry.destination.hasRoute<HistoryRoute>() -> "History"
            entry.destination.hasRoute<GraphRoute>() -> "Graph"
            entry.destination.hasRoute<OperationLineageRoute>() -> "Lineage(${entry.toRoute<OperationLineageRoute>().operationId})"
            else -> null
        }
    }

    private fun continueFromHistory(operationId: String, actionTag: String) {
        click(SemanticsTags.TOOLBAR_HISTORY)
        click(SemanticsTags.HISTORY_ITEM_PREFIX + operationId)
        click(actionTag)
    }

    @Test
    fun `given continue used several times from history and chain when done then there is a single calculator in the stack`() {
        continueFromHistory("root", SemanticsTags.HISTORY_DETAIL_CONTINUE)
        continueFromHistory("a", SemanticsTags.HISTORY_DETAIL_EDIT)
        navigate(HistoryRoute)
        navigate(OperationLineageRoute("b"))
        click(SemanticsTags.LINEAGE_CONTINUE)

        assertEquals(listOf("Calculator"), stack())
        val route = navController.currentBackStackEntry!!.toRoute<CalculatorRoute>()
        assertEquals("b", route.continueFromOperationId)
    }

    @Test
    fun `given chain of a branch when moving between branches then the entry is replaced and back returns to history`() {
        navigate(HistoryRoute)
        navigate(OperationLineageRoute("a"))

        click(SemanticsTags.LINEAGE_NEXT_BRANCH)
        click(SemanticsTags.LINEAGE_NEXT_BRANCH)
        click(SemanticsTags.LINEAGE_PREVIOUS_BRANCH)
        val afterSwitching = stack()
        click(SemanticsTags.LINEAGE_BACK)

        assertEquals(listOf("Calculator", "History", "Lineage(b)"), afterSwitching)
        assertEquals(listOf("Calculator", "History"), stack())
    }

    @Test
    fun `given chain when an ancestor and a child are opened then they stack and back returns one by one`() {
        navigate(HistoryRoute)
        navigate(OperationLineageRoute("a"))

        click(SemanticsTags.LINEAGE_NODE_PREFIX + "root")
        click(SemanticsTags.LINEAGE_NODE_PREFIX + "b")
        val stacked = stack()
        click(SemanticsTags.LINEAGE_BACK)
        val afterBack = stack()

        assertEquals(listOf("Calculator", "History", "Lineage(a)", "Lineage(root)", "Lineage(b)"), stacked)
        assertEquals(listOf("Calculator", "History", "Lineage(a)", "Lineage(root)"), afterBack)
    }

    @Test
    fun `given history detail when view chain is clicked then the chain is pushed over the history`() {
        click(SemanticsTags.TOOLBAR_HISTORY)
        click(SemanticsTags.HISTORY_ITEM_PREFIX + "grandchild")
        click(SemanticsTags.HISTORY_DETAIL_LINEAGE)
        waitFor(SemanticsTags.LINEAGE_CURRENT)

        assertEquals(listOf("Calculator", "History", "Lineage(grandchild)"), stack())
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_NODE_PREFIX + "a").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("Calculator", "History", "Lineage(grandchild)", "Lineage(a)"), stack())
    }

    @Test
    fun `given continuation of an operation deleted meanwhile when the calculator opens then a snackbar says it was not found`() {
        runBlocking { database.operationDao().deleteById("c") }

        composeRule.runOnIdle {
            navController.navigate(CalculatorRoute(continueFromOperationId = "c")) { popUpTo<CalculatorRoute> { inclusive = true } }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Calculation not found")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(SemanticsTags.DISPLAY_EXPRESSION).assertTextEquals("0")
    }

    @Test
    fun `given open chain when its operation is deleted then it shows not found and back still works`() {
        navigate(HistoryRoute)
        navigate(OperationLineageRoute("c"))
        waitFor(SemanticsTags.LINEAGE_CURRENT)

        runBlocking { database.operationDao().deleteById("c") }
        waitFor(SemanticsTags.LINEAGE_NOT_FOUND)
        click(SemanticsTags.LINEAGE_BACK)

        assertEquals(listOf("Calculator", "History"), stack())
    }

    @Test
    fun `given the calculator when graphs are opened and x squared is typed then its curve is drawn and back returns`() {
        click(SemanticsTags.TOOLBAR_GRAPH)
        waitFor(SemanticsTags.GRAPH_SCREEN)
        assertEquals(listOf("Calculator", "Graph"), stack())

        val field = SemanticsMatcher("campo de função") { node ->
            node.config.getOrElseNullable(SemanticsProperties.TestTag) { null }
                ?.startsWith(SemanticsTags.GRAPH_FUNCTION_FIELD_PREFIX) == true
        }
        composeRule.onNode(field).performTextInput("x^2")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS).fetchSemanticsNode().config.getOrElse(PlotSegmentCount) { 0 } > 0
        }

        click(SemanticsTags.GRAPH_BACK)
        assertEquals(listOf("Calculator"), stack())
    }
}
