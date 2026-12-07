package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.compose.ui.geometry.Offset
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.effect.GraphUiEffect
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.AnalysisEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TableEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import com.br.persistentcalculator.feature.graph.presentation.state.TableInputError
import io.mockk.spyk
import io.mockk.verify
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Pontos notáveis e tabela de valores no [GraphViewModel] (spec 12, R1 e R2). */
@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle, advanceTimeBy e runCurrent
class GraphViewModelAnalysisTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private val GraphViewModel.ready: GraphUiState.Ready get() = uiState.value as GraphUiState.Ready

    /** Canvas de 1000 × 800 px (`x ∈ [−10, 10]`, `y ∈ [−8, 8]`) com `f₁` digitada e tudo assentado. */
    private fun TestScope.plotted(viewModel: GraphViewModel, text: String): GraphViewModel {
        advanceUntilIdle()
        viewModel.onEvent(ViewportEvent.CanvasSized(WIDTH_PX, HEIGHT_PX))
        viewModel.onEvent(FunctionEvent.TextChanged(viewModel.ready.functions.single().id, text))
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.analyzing(viewModel: GraphViewModel) = viewModel.also {
        it.onEvent(AnalysisEvent.Toggled)
        advanceUntilIdle()
    }

    private fun TestScope.effectsOf(viewModel: GraphViewModel): MutableList<GraphUiEffect> {
        val effects = mutableListOf<GraphUiEffect>()
        backgroundScope.launch { viewModel.uiEffect.collect { effects += it } }
        return effects
    }

    private fun createViewModel() = graphViewModel(mainDispatcher = mainDispatcherRule.testDispatcher)

    @Test
    fun `given analysis on when the function is plotted then its roots and minimum are marked by type`() = runViewModelTest {
        val viewModel = analyzing(plotted(createViewModel(), "x^2-4"))

        val points = viewModel.ready.analysis!!.functions.single().points
        val roots = points.filter { it.type == CriticalPointType.ROOT }
        val minimum = points.single { it.type == CriticalPointType.MINIMUM }
        assertTrue(viewModel.ready.isAnalysisEnabled)
        assertEquals(listOf(-2.0, 2.0), roots.map { it.x }.sorted().map { Math.round(it * 1e6) / 1e6 })
        assertEquals(0.0, minimum.x, 1e-6)
        assertEquals(-4.0, minimum.y, 1e-6)
        assertEquals(listOf(listOf(0)), points.map { it.colorIndexes }.distinct())
    }

    @Test
    fun `given two functions when analyzed then their intersections carry both colors`() = runViewModelTest {
        val viewModel = plotted(createViewModel(), "x^2-4")
        viewModel.onEvent(FunctionEvent.AddClicked)
        advanceUntilIdle()
        viewModel.onEvent(FunctionEvent.TextChanged(viewModel.ready.functions[1].id, "x"))
        analyzing(viewModel)

        val intersections = viewModel.ready.analysis!!.intersections
        assertEquals(2, intersections.size)
        assertTrue(intersections.all { it.type == CriticalPointType.INTERSECTION && it.colorIndexes == listOf(0, 1) })
        intersections.forEach { assertEquals(it.x * it.x - 4, it.y, 1e-6) }
    }

    @Test
    fun `given gesture in progress when frames keep coming then analysis waits 300 ms after the last one`() = runViewModelTest {
        val analyzer = spyk(functionAnalyzer())
        val viewModel = graphViewModel(mainDispatcher = mainDispatcherRule.testDispatcher, analyzer = analyzer)
        analyzing(plotted(viewModel, "x^2-4"))
        verify(exactly = 1) { analyzer.analyze(any(), any(), any(), any()) }

        repeat(10) {
            viewModel.onEvent(ViewportEvent.Transformed(panPx = Offset(10f, 0f), zoom = 1f, centroidPx = Offset.Zero))
            advanceTimeBy(100)
            runCurrent()
        }
        advanceTimeBy(GraphAnalysis.ANALYSIS_DELAY_MILLIS - 101)
        runCurrent()

        verify(exactly = 1) { analyzer.analyze(any(), any(), any(), any()) }

        advanceTimeBy(2)
        runCurrent()

        val finalViewport = viewModel.ready.viewport
        verify(exactly = 2) { analyzer.analyze(any(), any(), any(), any()) }
        verify(exactly = 1) { analyzer.analyze(any(), finalViewport, any(), any()) }
    }

    @Test
    fun `given analysis pending when the viewport changes then the older request never runs`() = runViewModelTest {
        val analyzer = spyk(functionAnalyzer())
        val analysisScheduler = TestCoroutineScheduler()
        val viewModel = graphViewModel(
            mainDispatcher = mainDispatcherRule.testDispatcher,
            analyzer = analyzer,
            defaultDispatcher = StandardTestDispatcher(analysisScheduler),
        )
        runCurrent()
        viewModel.onEvent(ViewportEvent.CanvasSized(WIDTH_PX, HEIGHT_PX))
        viewModel.onEvent(FunctionEvent.TextChanged(viewModel.ready.functions.single().id, "x"))
        viewModel.onEvent(AnalysisEvent.Toggled)
        advanceTimeBy(GraphFunctions.VALIDATION_DELAY_MILLIS + 1)
        repeat(2) {
            analysisScheduler.advanceUntilIdle()
            runCurrent()
        }
        advanceTimeBy(GraphAnalysis.ANALYSIS_DELAY_MILLIS + 1)
        runCurrent() // a análise do primeiro viewport fica pendente no DEFAULT

        viewModel.onEvent(ViewportEvent.AnimationFrame(Viewport(0.0, 4.0, -1.0, 1.0)))
        runCurrent() // o pedido novo cancela o anterior
        analysisScheduler.advanceUntilIdle() // termina o cancelamento do anterior, que nunca chega a analisar
        runCurrent() // só agora começa a espera do novo
        advanceTimeBy(GraphAnalysis.ANALYSIS_DELAY_MILLIS + 1)
        runCurrent()
        analysisScheduler.advanceUntilIdle()
        runCurrent()

        val viewports = mutableListOf<Viewport>()
        verify(exactly = 1) { analyzer.analyze(any(), capture(viewports), any(), any()) }
        assertEquals(Viewport(0.0, 4.0, -1.0, 1.0), viewports.single())
        assertNotNull(viewModel.ready.analysis)
    }

    @Test
    fun `given function edited when analysis is stale then markers go away until the new one arrives`() = runViewModelTest {
        val viewModel = analyzing(plotted(createViewModel(), "x^2-4"))

        viewModel.onEvent(FunctionEvent.TextChanged(viewModel.ready.functions.single().id, "x^2-9"))
        advanceTimeBy(GraphFunctions.VALIDATION_DELAY_MILLIS + 1)
        runCurrent()

        assertNull(viewModel.ready.analysis)

        advanceUntilIdle()

        val roots = viewModel.ready.analysis!!.functions.single().points.filter { it.type == CriticalPointType.ROOT }
        assertEquals(listOf(-3.0, 3.0), roots.map { Math.round(it.x * 1e6) / 1e6 }.sorted())
    }

    @Test
    fun `given marker tapped when shown then the card opens and closes on dismiss or when analysis is turned off`() = runViewModelTest {
        val viewModel = analyzing(plotted(createViewModel(), "x^2-4"))
        val minimum = viewModel.ready.analysis!!.allPoints.single { it.type == CriticalPointType.MINIMUM }

        viewModel.onEvent(AnalysisEvent.PointTapped(minimum))
        runCurrent()
        assertEquals(minimum, viewModel.ready.selectedPoint)

        viewModel.onEvent(AnalysisEvent.PointCardDismissed)
        runCurrent()
        assertNull(viewModel.ready.selectedPoint)

        viewModel.onEvent(AnalysisEvent.PointTapped(minimum))
        viewModel.onEvent(AnalysisEvent.Toggled)
        advanceUntilIdle()
        assertFalse(viewModel.ready.isAnalysisEnabled)
        assertNull(viewModel.ready.analysis)
        assertNull(viewModel.ready.selectedPoint)
    }

    @Test
    fun `given another card open when a list item is clicked then its card opens and the viewport is animated to center on it`() =
        runViewModelTest {
            val viewModel = analyzing(plotted(createViewModel(), "x^2-4"))
            val effects = effectsOf(viewModel)
            val points = viewModel.ready.analysis!!.allPoints
            val minimum = points.single { it.type == CriticalPointType.MINIMUM }
            viewModel.onEvent(AnalysisEvent.PointTapped(points.first { it.type == CriticalPointType.ROOT }))

            viewModel.onEvent(AnalysisEvent.PointListItemClicked(minimum))
            runCurrent()

            assertEquals(minimum, viewModel.ready.selectedPoint)

            val target = (effects.single() as GraphUiEffect.AnimateViewportTo).target
            assertEquals(minimum.x, (target.xMin + target.xMax) / 2, 1e-9)
            assertEquals(minimum.y, (target.yMin + target.yMax) / 2, 1e-9)
            assertEquals(viewModel.ready.viewport.width, target.width, 1e-9)
            assertEquals(viewModel.ready.viewport.height, target.height, 1e-9)
        }

    @Test
    fun `given a selected point when the graph moves and is analyzed again then the card follows the same point`() = runViewModelTest {
        val viewModel = analyzing(plotted(createViewModel(), "sin(x)+x/3"))
        // Recalculado com o gráfico 0,37 à direita, este máximo passa de x = 8,1938186 para 8,1938185.
        val maximum = viewModel.ready.analysis!!.allPoints.last { it.type == CriticalPointType.MAXIMUM }
        viewModel.onEvent(AnalysisEvent.PointTapped(maximum))
        val moved = viewModel.ready.viewport.let { Viewport(it.xMin + 0.37, it.xMax + 0.37, it.yMin, it.yMax) }

        viewModel.onEvent(ViewportEvent.AnimationFrame(moved))
        advanceUntilIdle()

        val selected = viewModel.ready.selectedPoint!!
        assertEquals(CriticalPointType.MAXIMUM, selected.type)
        assertEquals(maximum.x, selected.x, 1e-6)
        assertTrue(selected in viewModel.ready.analysis!!.allPoints)
    }

    @Test
    fun `given table opened when shown then it starts at the first x tick with the tick step up to the last tick`() = runViewModelTest {
        val viewModel = plotted(createViewModel(), "x^2")

        viewModel.onEvent(TableEvent.Opened)
        runCurrent()

        val table = viewModel.ready.table!!
        assertEquals("-10", table.startText)
        assertEquals("5", table.stepText)
        assertNull(table.error)
        assertEquals(listOf(0), table.colorIndexes)
        assertEquals(listOf("-10", "-5", "0", "5", "10"), table.rows.map { it.x.toPlainString() })
        assertEquals(listOf(100.0, 25.0, 0.0, 25.0, 100.0), table.rows.map { it.values.single() })
    }

    @Test
    fun `given table inputs when edited then comma and minus sign are accepted and x stays exact`() = runViewModelTest {
        val viewModel = plotted(createViewModel(), "sqrt(x)")
        viewModel.onEvent(TableEvent.Opened)

        viewModel.onEvent(TableEvent.StartChanged("−1"))
        viewModel.onEvent(TableEvent.StepChanged("0,1"))
        runCurrent()

        val rows = viewModel.ready.table!!.rows
        assertEquals(BigDecimal("0.3"), rows[13].x)
        assertTrue(rows.first().values.single().isNaN())
    }

    @Test
    fun `given invalid table inputs when edited then the error shows and the table is empty`() = runViewModelTest {
        val viewModel = plotted(createViewModel(), "x")
        viewModel.onEvent(TableEvent.Opened)

        viewModel.onEvent(TableEvent.StepChanged("0"))
        runCurrent()
        assertEquals(TableInputError.INVALID_STEP, viewModel.ready.table!!.error)
        assertTrue(viewModel.ready.table!!.rows.isEmpty())

        viewModel.onEvent(TableEvent.StepChanged("1"))
        viewModel.onEvent(TableEvent.StartChanged("abc"))
        runCurrent()
        assertEquals(TableInputError.INVALID_START, viewModel.ready.table!!.error)

        viewModel.onEvent(TableEvent.Dismissed)
        runCurrent()
        assertNull(viewModel.ready.table)
    }

    private companion object {
        const val WIDTH_PX = 1000
        const val HEIGHT_PX = 800
    }
}
