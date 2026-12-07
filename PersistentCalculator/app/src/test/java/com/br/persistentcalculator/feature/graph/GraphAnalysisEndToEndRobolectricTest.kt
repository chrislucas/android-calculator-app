package com.br.persistentcalculator.feature.graph

import android.content.Context
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.MainActivity
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.data.local.GraphDatabase
import com.br.persistentcalculator.feature.graph.data.local.GraphFunctionEntity
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.GraphPreferences
import com.br.persistentcalculator.feature.graph.domain.repository.GraphPreferencesRepository
import com.br.persistentcalculator.feature.graph.presentation.component.PlotMarkerTypes
import java.time.Duration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Ponta a ponta da análise de funções (spec 12): Activity real, Koin do app, `graph.db` em arquivo (o diretório do app no
 * Robolectric é temporário, um por teste) e o DataStore do app. As esperas do gráfico (validação, análise e gravação) são
 * `delay` na main: [waitFor] avança o relógio do looper principal a cada volta.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class GraphAnalysisEndToEndRobolectricTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun waitFor(condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(LOOPER_STEP_MILLIS))
            composeRule.waitForIdle()
            condition()
        }
    }

    private fun exists(tag: String) = composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun hasTagStartingWith(prefix: String) = SemanticsMatcher("tag começa com $prefix") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

    private fun functionField() = composeRule.onNode(hasTagStartingWith(SemanticsTags.GRAPH_FUNCTION_FIELD_PREFIX))

    /** Só o que foi digitado (o campo vazio também expõe o texto de dica). */
    private fun functionText(): String = functionField().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun markerTypes(): List<CriticalPointType> =
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_CANVAS).fetchSemanticsNode().config.getOrNull(PlotMarkerTypes).orEmpty()

    private fun openGraph() {
        waitFor { exists(SemanticsTags.CALCULATOR_SCREEN) }
        composeRule.onNodeWithTag(SemanticsTags.TOOLBAR_GRAPH).performClick()
        waitFor { exists(SemanticsTags.GRAPH_SCREEN) }
    }

    private fun plotParabolaWithAnalysis() {
        functionField().performTextInput("x^2-4")
        composeRule.onNodeWithTag(SemanticsTags.GRAPH_ANALYZE).performClick()
        waitFor { markerTypes().size == EXPECTED_MARKERS.size }
    }

    /** Lê o `graph.db` com outra instância do Room: o que está no arquivo, não o que está na memória do app. */
    private fun storedOnDisk(): List<GraphFunctionEntity> {
        val database = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            GraphDatabase::class.java,
            GraphDatabase.NAME,
        )
            .build()
        return try {
            runBlocking { database.graphFunctionDao().getAll() }
        } finally {
            database.close()
        }
    }

    private fun storedPreferences(): GraphPreferences = runBlocking { GlobalContext.get().get<GraphPreferencesRepository>().read() }

    @Test
    fun `given x squared minus 4 when analyze is turned on then two roots and one minimum are marked`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openGraph()

            plotParabolaWithAnalysis()

            assertEquals(EXPECTED_MARKERS, markerTypes())
            composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINTS_BUTTON).performClick()
            waitFor { exists(SemanticsTags.GRAPH_POINT_LIST) }
            composeRule.onNodeWithTag(SemanticsTags.GRAPH_POINT_ITEM_PREFIX + 1).performClick()
            waitFor { !exists(SemanticsTags.GRAPH_POINT_LIST) }
        }
    }

    @Test
    fun `given function and analysis when the activity is recreated then both come back`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            openGraph()
            plotParabolaWithAnalysis()

            scenario.recreate()

            waitFor { exists(SemanticsTags.GRAPH_SCREEN) && markerTypes().size == EXPECTED_MARKERS.size }
            assertEquals("x^2-4", functionText())
            composeRule.onNodeWithTag(SemanticsTags.GRAPH_ANALYZE).assertIsSelected()
            assertEquals(EXPECTED_MARKERS, markerTypes())
        }
    }

    @Test
    fun `given function and analysis saved when the app is opened again then they are read back from storage`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openGraph()
            plotParabolaWithAnalysis()
            waitFor { storedOnDisk().map { it.source } == listOf("x^2-4") && storedPreferences().isAnalysisEnabled }
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            openGraph()

            waitFor { markerTypes().size == EXPECTED_MARKERS.size }
            assertEquals("x^2-4", functionText())
            composeRule.onNodeWithTag(SemanticsTags.GRAPH_ANALYZE).assertIsSelected()
        }
    }

    @Test
    fun `given saved functions when clear graphs is confirmed then storage is empty and reopening shows an empty graph`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            openGraph()
            functionField().performTextInput("x")
            waitFor { storedOnDisk().isNotEmpty() }

            composeRule.onNodeWithTag(SemanticsTags.GRAPH_MENU).performClick()
            composeRule.onNodeWithTag(SemanticsTags.GRAPH_MENU_CLEAR).performClick()
            composeRule.onNodeWithTag(SemanticsTags.GRAPH_CLEAR_CONFIRM).performClick()

            waitFor { storedOnDisk().isEmpty() }
            assertEquals("", functionText())
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            openGraph()

            assertEquals("", functionText())
            assertTrue(storedOnDisk().isEmpty())
        }
    }

    private companion object {
        const val LOOPER_STEP_MILLIS = 100L
        val EXPECTED_MARKERS = listOf(CriticalPointType.ROOT, CriticalPointType.MINIMUM, CriticalPointType.ROOT)
    }
}
