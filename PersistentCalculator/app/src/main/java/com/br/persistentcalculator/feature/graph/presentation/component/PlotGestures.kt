package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TraceEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import kotlin.math.abs
import kotlin.math.pow

/**
 * Gestos do gráfico (R4), em três `pointerInput` com chaves estáveis. A ordem importa: o último da cadeia recebe o evento
 * primeiro, então o cursor de leitura (pressionar e arrastar) vence o arraste simples quando o toque longo acontece.
 * - Arrastar e pinça mudam o viewport no mesmo quadro (`Transformed`); ao soltar um arraste com velocidade, inércia.
 * - Toque duplo aproxima no ponto tocado; toque simples vai para [onTap] (marcadores da análise, spec 12).
 * - Roda do mouse (ou rolagem do touchpad) aproxima e afasta no ponteiro, como nos quadros infinitos.
 */
internal fun Modifier.plotGestures(motion: ViewportMotion, onEvent: (GraphUiEvent) -> Unit, onTap: (Offset) -> Unit = {}): Modifier = this
    .pointerInput(motion) { detectTransformWithVelocity(motion, onEvent) }
    .pointerInput(motion) { detectScrollZoom(motion, onEvent) }
    .pointerInput(Unit) { detectTapGestures(onTap = onTap, onDoubleTap = { onEvent(ViewportEvent.DoubleTapped(it)) }) }
    .pointerInput(Unit) {
        detectDragGesturesAfterLongPress(
            onDragStart = { onEvent(TraceEvent.Started(it)) },
            onDrag = { change, _ -> onEvent(TraceEvent.Moved(change.position)) },
            onDragEnd = { onEvent(TraceEvent.Ended) },
            onDragCancel = { onEvent(TraceEvent.Ended) },
        )
    }

/** Cada passo da roda multiplica o zoom por [WheelZoom.FACTOR_PER_STEP] em volta do ponteiro; rolar para baixo afasta. */
private suspend fun PointerInputScope.detectScrollZoom(motion: ViewportMotion, onEvent: (GraphUiEvent) -> Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull()
            if (event.type == PointerEventType.Scroll && change != null && change.scrollDelta.y != 0f) {
                motion.stop()
                onEvent(ViewportEvent.Transformed(Offset.Zero, WheelZoom.FACTOR_PER_STEP.pow(-change.scrollDelta.y), change.position))
                change.consume()
            }
        }
    }
}

private object WheelZoom {
    const val FACTOR_PER_STEP = 1.2f
}

/** Mesma regra do `detectTransformGestures` (passar do *touch slop* antes de mover), mais a velocidade para a inércia. */
private suspend fun PointerInputScope.detectTransformWithVelocity(motion: ViewportMotion, onEvent: (GraphUiEvent) -> Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        motion.stop()
        val gesture = TransformGesture(touchSlop = viewConfiguration.touchSlop, widthPx = size.width)
        do {
            val event = awaitPointerEvent()
            val isCanceled = event.changes.any { it.isConsumed }
            if (isCanceled) gesture.cancel()
            if (!isCanceled && gesture.track(event)) {
                onEvent(ViewportEvent.Transformed(event.calculatePan(), event.calculateZoom(), event.calculateCentroid(useCurrent = false)))
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (!isCanceled && event.changes.any { it.pressed })
        if (gesture.shouldFling) motion.fling(gesture.velocity(), onEvent)
    }
}

/**
 * Um gesto de arrastar/pinça em andamento: decide quando ele passou do *touch slop* e guarda a velocidade. Só o arraste com
 * um dedo continua por inércia; soltar uma pinça deixa o gráfico onde está.
 */
private class TransformGesture(private val touchSlop: Float, private val widthPx: Int) {
    private val velocityTracker = VelocityTracker()
    private var accumulatedPan = Offset.Zero
    private var accumulatedZoom = 1f
    private var isTransforming = false
    private var wasPinch = false
    private var wasCanceled = false

    val shouldFling: Boolean get() = isTransforming && !wasPinch && !wasCanceled

    /** Devolve `true` se este evento deve mover o viewport. */
    fun track(event: PointerEvent): Boolean {
        wasPinch = wasPinch || event.changes.count { it.pressed } > 1
        event.changes.firstOrNull()?.let { velocityTracker.addPosition(it.uptimeMillis, it.position) }
        if (!isTransforming) {
            accumulatedPan += event.calculatePan()
            accumulatedZoom *= event.calculateZoom()
            val zoomMotionPx = abs(1 - accumulatedZoom) * widthPx / 2
            isTransforming = accumulatedPan.getDistance() > touchSlop || zoomMotionPx > touchSlop
        }
        return isTransforming
    }

    /** Outro detector consumiu o evento (ex.: o cursor de leitura começou): sem inércia. */
    fun cancel() {
        wasCanceled = true
    }

    fun velocity() = velocityTracker.calculateVelocity()
}
