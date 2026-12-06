package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.testing.FakeIdProvider
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import com.br.persistentcalculator.feature.graph.domain.sampling.DiscontinuityDetector
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import com.br.persistentcalculator.feature.graph.domain.viewport.ScreenMapper
import com.br.persistentcalculator.feature.graph.presentation.effect.GraphUiEffect
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ModeEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TraceEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.event.PanDirection
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import io.mockk.spyk
import io.mockk.verify
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.CoroutineDispatcher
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle, advanceTimeBy e runCurrent
class GraphViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val parser = FunctionDefinitionParser(ExpressionEngine())

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        sampler: FunctionSampler = FunctionSampler(DiscontinuityDetector()),
        defaultDispatcher: CoroutineDispatcher = mainDispatcherRule.testDispatcher,
    ) = GraphViewModel(
        savedStateHandle = savedStateHandle,
        parser = parser,
        sampler = sampler,
        idProvider = FakeIdProvider(),
        defaultDispatcher = defaultDispatcher,
        mainDispatcher = mainDispatcherRule.testDispatcher,
    )

    private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcherRule.testDispatcher) { block() }

    private val GraphViewModel.ready: GraphUiState.Ready get() = uiState.value as GraphUiState.Ready

    private fun GraphViewModel.functionId(index: Int = 0) = ready.functions[index].id

    /** Canvas de 1000 × 800 px: o viewport padrão fica `x ∈ [−10, 10]`, `y ∈ [−8, 8]` (unidades quadradas). */
    private fun TestScope.sized(viewModel: GraphViewModel) = viewModel.also {
        it.onEvent(ViewportEvent.CanvasSized(WIDTH_PX, HEIGHT_PX))
        advanceUntilIdle()
    }

    private fun TestScope.typed(viewModel: GraphViewModel, text: String, index: Int = 0) = viewModel.also {
        it.onEvent(FunctionEvent.TextChanged(it.functionId(index), text))
        advanceUntilIdle()
    }

    private fun assertViewport(expected: Viewport, actual: Viewport) {
        listOf(
            expected.xMin to actual.xMin,
            expected.xMax to actual.xMax,
            expected.yMin to actual.yMin,
            expected.yMax to actual.yMax,
        ).forEach { (want, got) -> assertEquals("$actual", want, got, 1e-9) }
    }

    private fun TestScope.effectsOf(viewModel: GraphViewModel): MutableList<GraphUiEffect> {
        val effects = mutableListOf<GraphUiEffect>()
        backgroundScope.launch { viewModel.uiEffect.collect { effects += it } }
        return effects
    }

    @Test
    fun `given new screen when shown then it has one empty function in the first color and radians`() = runViewModelTest {
        val viewModel = createViewModel().also { advanceUntilIdle() }

        val function = viewModel.ready.functions.single()
        assertEquals("", function.text)
        assertEquals(0, function.colorIndex)
        assertEquals(1, function.labelNumber)
        assertNull(function.error)
        assertTrue(viewModel.ready.plots.isEmpty())
        assertEquals(AngleMode.RAD, viewModel.ready.angleMode)
    }

    @Test
    fun `given functions when added up to the limit then each gets the next color and the seventh is refused`() = runViewModelTest {
        val viewModel = createViewModel()
        val effects = effectsOf(viewModel)

        repeat(6) { viewModel.onEvent(FunctionEvent.AddClicked) }
        advanceUntilIdle()

        assertEquals((0..5).toList(), viewModel.ready.functions.map { it.colorIndex })
        assertFalse(viewModel.ready.canAddFunction)
        assertEquals(listOf<GraphUiEffect>(GraphUiEffect.ShowMessage(R.string.graph_function_limit)), effects)
    }

    @Test
    fun `given removed function when another is added then it takes the freed color and label`() = runViewModelTest {
        val viewModel = createViewModel()
        repeat(2) { viewModel.onEvent(FunctionEvent.AddClicked) }
        advanceUntilIdle()

        viewModel.onEvent(FunctionEvent.RemoveClicked(viewModel.functionId(1)))
        viewModel.onEvent(FunctionEvent.AddClicked)
        advanceUntilIdle()

        assertEquals(listOf(0, 2, 1), viewModel.ready.functions.map { it.colorIndex })
    }

    @Test
    fun `given text typed when less than 300 ms passed then it is not validated yet`() = runViewModelTest {
        val viewModel = sized(createViewModel())

        viewModel.onEvent(FunctionEvent.TextChanged(viewModel.functionId(), "x^"))
        advanceTimeBy(GraphFunctions.VALIDATION_DELAY_MILLIS - 1)
        runCurrent()

        assertEquals("x^", viewModel.ready.functions.single().text)
        assertNull(viewModel.ready.functions.single().error)

        advanceTimeBy(2)
        runCurrent()

        assertEquals(SyntaxError.MissingOperand(position = 2, isIncomplete = true), viewModel.ready.functions.single().error)
    }

    @Test
    fun `given keys typed quickly when validated then only the last text counts and revision goes up once`() = runViewModelTest {
        val viewModel = sized(createViewModel())
        val id = viewModel.functionId()

        listOf("x", "x^", "x^2").forEach {
            viewModel.onEvent(FunctionEvent.TextChanged(id, it))
            advanceTimeBy(100)
        }
        advanceUntilIdle()

        val function = viewModel.ready.functions.single()
        assertEquals(1, function.revision)
        assertNull(function.error)
        assertEquals(listOf(id), viewModel.ready.plots.map { it.functionId })
    }

    @Test
    fun `given valid curve when text becomes invalid then the error shows and the curve goes away`() = runViewModelTest {
        val viewModel = typed(sized(createViewModel()), "x^2")
        assertEquals(1, viewModel.ready.plots.size)

        typed(viewModel, "x^2+")

        assertEquals(SyntaxError.MissingOperand(position = 4, isIncomplete = true), viewModel.ready.functions.single().error)
        assertTrue(viewModel.ready.plots.isEmpty())
        assertEquals(1, viewModel.ready.functions.single().revision)
    }

    @Test
    fun `given valid function when it changes to another valid one then revision goes up and the curve is replaced`() = runViewModelTest {
        val viewModel = typed(sized(createViewModel()), "x^2")

        typed(viewModel, "2x")

        assertEquals(2, viewModel.ready.functions.single().revision)
        assertEquals(2, viewModel.ready.plots.single().revision)
    }

    @Test
    fun `given hidden or empty functions when sampled then only visible valid ones are drawn`() = runViewModelTest {
        val viewModel = typed(sized(createViewModel()), "x")
        viewModel.onEvent(FunctionEvent.AddClicked)
        viewModel.onEvent(FunctionEvent.AddClicked)
        advanceUntilIdle()
        typed(viewModel, "x^2", index = 1)

        viewModel.onEvent(FunctionEvent.VisibilityToggled(viewModel.functionId(0)))
        advanceUntilIdle()

        assertEquals(listOf(viewModel.functionId(1)), viewModel.ready.plots.map { it.functionId })
        assertFalse(viewModel.ready.functions[0].isVisible)
    }

    @Test
    fun `given viewport when sampled then the curve extends a quarter of the span beyond each border`() = runViewModelTest {
        val viewModel = typed(sized(createViewModel()), "x")

        val segment = viewModel.ready.plots.single().segments.single()

        assertEquals(-15.0, segment.xs.first(), 1e-9)
        assertEquals(15.0, segment.xs.last(), 1e-9)
    }

    @Test
    fun `given canvas sized when shown then the standard viewport has square units`() = runViewModelTest {
        val viewModel = sized(createViewModel())

        assertEquals(Viewport(-10.0, 10.0, -8.0, 8.0), viewModel.ready.viewport)
        assertTrue(viewModel.ready.axis.x.ticks.any { it.value == 0.0 })
    }

    @Test
    fun `given drag when transformed then the viewport moves in the same event`() = runViewModelTest {
        val viewModel = sized(createViewModel())

        viewModel.onEvent(ViewportEvent.Transformed(panPx = Offset(100f, -80f), zoom = 1f, centroidPx = Offset(500f, 400f)))
        runCurrent()

        assertViewport(Viewport(-12.0, 8.0, -9.6, 6.4), viewModel.ready.viewport)
    }

    @Test
    fun `given pinch when transformed then the point under the centroid stays under it`() = runViewModelTest {
        val viewModel = sized(createViewModel())
        val centroid = Offset(250f, 200f)
        val before = ScreenMapper(viewModel.ready.viewport, WIDTH_PX, HEIGHT_PX)
        val worldX = before.toWorldX(centroid.x.toDouble())
        val worldY = before.toWorldY(centroid.y.toDouble())

        viewModel.onEvent(ViewportEvent.Transformed(panPx = Offset.Zero, zoom = 2f, centroidPx = centroid))
        runCurrent()

        val after = ScreenMapper(viewModel.ready.viewport, WIDTH_PX, HEIGHT_PX)
        assertEquals(10.0, viewModel.ready.viewport.width, 1e-9)
        assertEquals(centroid.x.toDouble(), after.toScreenX(worldX), 1e-6)
        assertEquals(centroid.y.toDouble(), after.toScreenY(worldY), 1e-6)
    }

    @Test
    fun `given double tap when handled then the viewport is animated to twice the zoom at that point`() = runViewModelTest {
        val viewModel = sized(createViewModel())
        val effects = effectsOf(viewModel)

        viewModel.onEvent(ViewportEvent.DoubleTapped(Offset(750f, 400f)))
        runCurrent()

        assertEquals(listOf<GraphUiEffect>(GraphUiEffect.AnimateViewportTo(Viewport(-2.5, 7.5, -4.0, 4.0))), effects)
        assertEquals(Viewport(-10.0, 10.0, -8.0, 8.0), viewModel.ready.viewport)
    }

    @Test
    fun `given zoom buttons fit and accessibility pan when pressed then each animates to its target`() = runViewModelTest {
        val viewModel = sized(createViewModel())
        val effects = effectsOf(viewModel)

        viewModel.onEvent(ViewportEvent.ZoomInClicked)
        viewModel.onEvent(ViewportEvent.ZoomOutClicked)
        viewModel.onEvent(ViewportEvent.AccessibilityPan(PanDirection.RIGHT))
        viewModel.onEvent(ViewportEvent.AccessibilityPan(PanDirection.UP))
        viewModel.onEvent(ViewportEvent.AnimationFrame(Viewport(0.0, 1.0, 0.0, 1.0)))
        viewModel.onEvent(ViewportEvent.FitClicked)
        runCurrent()

        assertEquals(
            listOf(
                Viewport(-5.0, 5.0, -4.0, 4.0),
                Viewport(-20.0, 20.0, -16.0, 16.0),
                Viewport(-5.0, 15.0, -8.0, 8.0),
                Viewport(-10.0, 10.0, -4.0, 12.0),
                Viewport(-10.0, 10.0, -8.0, 8.0),
            ),
            effects.map { (it as GraphUiEffect.AnimateViewportTo).target },
        )
    }

    @Test
    fun `given animation frame when received then the viewport follows it`() = runViewModelTest {
        val viewModel = sized(createViewModel())

        viewModel.onEvent(ViewportEvent.AnimationFrame(Viewport(-1.0, 1.0, -2.0, 2.0)))
        runCurrent()

        assertEquals(Viewport(-1.0, 1.0, -2.0, 2.0), viewModel.ready.viewport)
    }

    @Test
    fun `given trace when the finger moves then each visible function is read at x and undefined values are NaN`() = runViewModelTest {
        val viewModel = typed(sized(createViewModel()), "sqrt(x)")
        viewModel.onEvent(FunctionEvent.AddClicked)
        advanceUntilIdle()
        typed(viewModel, "x^2", index = 1)

        viewModel.onEvent(TraceEvent.Started(Offset(250f, 0f)))
        runCurrent()
        val atMinusFive = viewModel.ready.trace!!

        viewModel.onEvent(TraceEvent.Moved(Offset(700f, 0f)))
        runCurrent()
        val atFour = viewModel.ready.trace!!

        assertEquals(-5.0, atMinusFive.x, 1e-9)
        assertTrue(atMinusFive.values[0].y.isNaN())
        assertEquals(25.0, atMinusFive.values[1].y, 1e-9)
        assertEquals(listOf(1, 2), atFour.values.map { it.labelNumber })
        assertEquals(2.0, atFour.values[0].y, 1e-9)

        viewModel.onEvent(TraceEvent.Ended)
        runCurrent()
        assertNull(viewModel.ready.trace)
    }

    @Test
    fun `given angle mode toggled when sampled then curves and trace use degrees`() = runViewModelTest {
        val viewModel = typed(sized(createViewModel()), "sin(x)")
        val radians = viewModel.ready.plots.single()
        viewModel.onEvent(TraceEvent.Started(Offset(1000f, 0f)))

        viewModel.onEvent(ModeEvent.AngleModeToggled)
        advanceUntilIdle()

        val degrees = viewModel.ready.plots.single()
        assertEquals(AngleMode.DEG, viewModel.ready.angleMode)
        assertNotEquals(radians, degrees)
        assertEquals(sin(Math.toRadians(10.0)), viewModel.ready.trace!!.values.single().y, 1e-12)
    }

    @Test
    fun `given saved state when the screen is recreated then functions viewport and angle mode come back`() = runViewModelTest {
        val handle = SavedStateHandle()
        val first = typed(sized(createViewModel(handle)), "x^2")
        first.onEvent(FunctionEvent.AddClicked)
        advanceUntilIdle()
        typed(first, "abs(", index = 1)
        first.onEvent(FunctionEvent.VisibilityToggled(first.functionId(1)))
        first.onEvent(ViewportEvent.AnimationFrame(Viewport(-2.0, 2.0, -1.6, 1.6)))
        first.onEvent(ModeEvent.AngleModeToggled)
        advanceUntilIdle()

        val restored = createViewModel(handle).also { advanceUntilIdle() }

        assertEquals(first.ready.functions.map { it.copy(revision = 0) }, restored.ready.functions.map { it.copy(revision = 0) })
        assertEquals(Viewport(-2.0, 2.0, -1.6, 1.6), restored.ready.viewport)
        assertEquals(AngleMode.DEG, restored.ready.angleMode)
        assertEquals(listOf(restored.functionId(0)), restored.ready.plots.map { it.functionId })
    }

    @Test
    fun `given canvas rotated when resized then the x range stays and units stay square`() = runViewModelTest {
        val viewModel = sized(createViewModel())

        viewModel.onEvent(ViewportEvent.CanvasSized(widthPx = 800, heightPx = 1000))
        runCurrent()

        assertEquals(Viewport(-10.0, 10.0, -12.5, 12.5), viewModel.ready.viewport)
    }

    @Test
    fun `given viewport changed while sampling is pending when the newer request runs then the older one never samples`() =
        runViewModelTest {
            val sampler = spyk(FunctionSampler(DiscontinuityDetector()))
            val samplingScheduler = TestCoroutineScheduler()
            val viewModel = createViewModel(sampler = sampler, defaultDispatcher = StandardTestDispatcher(samplingScheduler))
            viewModel.onEvent(FunctionEvent.TextChanged(viewModel.functionId(), "x"))
            advanceTimeBy(GraphFunctions.VALIDATION_DELAY_MILLIS + 1)
            samplingScheduler.advanceUntilIdle()
            runCurrent()

            viewModel.onEvent(ViewportEvent.CanvasSized(WIDTH_PX, HEIGHT_PX))
            runCurrent() // amostragem do primeiro viewport fica pendente no DEFAULT
            viewModel.onEvent(ViewportEvent.AnimationFrame(Viewport(0.0, 4.0, -1.0, 1.0)))
            runCurrent() // o pedido novo cancela o anterior
            repeat(2) {
                // termina o cancelamento do anterior; depois roda o novo
                samplingScheduler.advanceUntilIdle()
                runCurrent()
            }

            val areas = mutableListOf<Viewport>()
            verify(exactly = 1) { sampler.sample(any(), capture(areas), any(), any()) }
            assertEquals(Viewport(-1.0, 5.0, -1.5, 1.5), areas.single())
            val segment = viewModel.ready.plots.single().segments.single()
            assertTrue(abs(segment.xs.first() + 1.0) < 1e-9)
        }

    private companion object {
        const val WIDTH_PX = 1000
        const val HEIGHT_PX = 800
    }
}
