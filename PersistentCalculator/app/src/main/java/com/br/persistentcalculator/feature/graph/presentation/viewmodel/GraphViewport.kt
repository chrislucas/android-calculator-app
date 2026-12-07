package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.viewport.ScreenMapper
import com.br.persistentcalculator.feature.graph.presentation.event.PanDirection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Viewport e tamanho do canvas, que mudam juntos (a amostragem precisa dos dois). [canvasSize] é null antes do layout. */
internal data class ViewportState(val viewport: Viewport, val canvasSize: IntSize?)

/**
 * Viewport do gráfico (spec 11, R4 e R5.3), dono do [GraphViewModel]. Converte pixels do canvas em mundo com o
 * [ScreenMapper] e guarda viewport e tamanho no [SavedStateHandle] a cada mudança.
 *
 * - Sem viewport salvo, o primeiro tamanho do canvas define o padrão com unidades quadradas.
 * - Viewport gravado no DataStore ([restoreStored], spec 12) não traz o tamanho do canvas: no primeiro tamanho, a faixa de
 *   `x` e o centro ficam e a de `y` se ajusta para unidades quadradas.
 * - Quando o canvas muda de tamanho (rotação), a faixa de `x` fica e a de `y` acompanha a nova proporção, mantendo a
 *   relação entre as unidades dos dois eixos.
 * - Os gestos mudam o viewport na hora ([transform]); zoom por botão, toque duplo, enquadrar e as ações de acessibilidade
 *   só calculam o alvo, que a tela anima.
 */
internal class GraphViewport(private val savedStateHandle: SavedStateHandle) {
    private val restoredViewport = savedStateHandle.get<DoubleArray>(KEY_VIEWPORT)?.let { Viewport(it[0], it[1], it[2], it[3]) }
    private var storedViewport: Viewport? = null

    /** O [SavedStateHandle] tem viewport: ele vale mais que o gravado no DataStore (spec 12, R3.3). */
    val hasSavedState: Boolean = restoredViewport != null

    private val _state = MutableStateFlow(
        ViewportState(
            viewport = restoredViewport ?: Viewport.standard(aspectRatio = 1.0),
            canvasSize = savedStateHandle.get<IntArray>(KEY_SIZE)?.let { IntSize(it[0], it[1]) },
        ),
    )
    val state: StateFlow<ViewportState> = _state.asStateFlow()

    val current: Viewport get() = _state.value.viewport

    fun resize(widthPx: Int, heightPx: Int) {
        val size = IntSize(widthPx, heightPx)
        val previous = _state.value
        if (widthPx <= 0 || heightPx <= 0 || previous.canvasSize == size) return
        val viewport = when {
            previous.canvasSize != null -> keepingUnits(previous.viewport, previous.canvasSize, size)
            storedViewport != null -> keepingUnits(previous.viewport, previous = null, size)
            restoredViewport == null -> Viewport.standard(aspectRatio = heightPx.toDouble() / widthPx)
            else -> previous.viewport
        }
        publish(ViewportState(viewport, size))
    }

    /** Viewport gravado no DataStore; com o canvas já medido, ajusta `y` na hora. */
    fun restoreStored(viewport: Viewport) {
        storedViewport = viewport
        val size = _state.value.canvasSize
        publish(ViewportState(if (size == null) viewport else keepingUnits(viewport, previous = null, size), size))
    }

    /** Arrastar e pinça (R4.1): desloca pelo [panPx] e aproxima [zoom] vezes mantendo o [centroidPx] sob os dedos. */
    fun transform(panPx: Offset, zoom: Float, centroidPx: Offset) {
        val size = _state.value.canvasSize ?: return
        val panned = current.pan(deltaX = -panPx.x * current.width / size.width, deltaY = panPx.y * current.height / size.height)
        val mapper = ScreenMapper(panned, size.width, size.height)
        set(panned.zoom(zoom.toDouble(), mapper.toWorldX(centroidPx.x.toDouble()), mapper.toWorldY(centroidPx.y.toDouble())))
    }

    fun set(viewport: Viewport) = publish(_state.value.copy(viewport = viewport))

    /** Aproxima [factor] vezes mantendo fixo o ponto em [positionPx] (ou o centro, sem posição). */
    fun zoomedAt(factor: Double, positionPx: Offset? = null): Viewport {
        val size = _state.value.canvasSize
        if (positionPx == null ||
            size == null
        ) {
            return current.zoom(factor, (current.xMin + current.xMax) / 2, (current.yMin + current.yMax) / 2)
        }
        val mapper = ScreenMapper(current, size.width, size.height)
        return current.zoom(factor, mapper.toWorldX(positionPx.x.toDouble()), mapper.toWorldY(positionPx.y.toDouble()))
    }

    /** Enquadrar (R4.4): o viewport padrão com unidades quadradas para o canvas atual. */
    fun standard(): Viewport = Viewport.standard(aspectRatio = _state.value.canvasSize?.let { it.height.toDouble() / it.width } ?: 1.0)

    /** O mesmo tamanho de janela, com ([x], [y]) no centro (spec 12, R1.5: item da lista de pontos). */
    fun centeredOn(x: Double, y: Double): Viewport =
        current.pan(deltaX = x - (current.xMin + current.xMax) / 2, deltaY = y - (current.yMin + current.yMax) / 2)

    /** A janela anda [PAN_FRACTION] da largura ou da altura na [direction] (LEFT mostra `x` menores). */
    fun panned(direction: PanDirection): Viewport = when (direction) {
        PanDirection.LEFT -> current.pan(-current.width * PAN_FRACTION, 0.0)
        PanDirection.RIGHT -> current.pan(current.width * PAN_FRACTION, 0.0)
        PanDirection.UP -> current.pan(0.0, current.height * PAN_FRACTION)
        PanDirection.DOWN -> current.pan(0.0, -current.height * PAN_FRACTION)
    }

    fun worldX(positionPx: Offset): Double {
        val size = _state.value.canvasSize ?: IntSize(1, 1)
        return ScreenMapper(current, size.width, size.height).toWorldX(positionPx.x.toDouble())
    }

    /** A faixa de `x` e o centro ficam; `y` se ajusta a [size] com a relação de unidades de [previous] (sem ele, quadradas). */
    private fun keepingUnits(viewport: Viewport, previous: IntSize?, size: IntSize): Viewport {
        val unitsRatio = previous?.let { (viewport.height / it.height) / (viewport.width / it.width) } ?: 1.0
        val newHeight = viewport.width / size.width * size.height * unitsRatio
        return viewport.zoomAxes(1.0, viewport.height / newHeight, (viewport.xMin + viewport.xMax) / 2, (viewport.yMin + viewport.yMax) / 2)
    }

    private fun publish(state: ViewportState) {
        _state.value = state
        with(state.viewport) { savedStateHandle[KEY_VIEWPORT] = doubleArrayOf(xMin, xMax, yMin, yMax) }
        state.canvasSize?.let { savedStateHandle[KEY_SIZE] = intArrayOf(it.width, it.height) }
    }

    private companion object {
        const val PAN_FRACTION = 0.25
        const val KEY_VIEWPORT = "graph.viewport"
        const val KEY_SIZE = "graph.canvas_size"
    }
}
