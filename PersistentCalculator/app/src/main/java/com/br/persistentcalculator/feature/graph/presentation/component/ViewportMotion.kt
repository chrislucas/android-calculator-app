package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Movimento do viewport que continua sem o dedo: inércia (R3.3) e animações até um alvo (R3.2). Só um movimento por vez;
 * um toque novo para o atual ([stop]). Na inércia, cada quadro do decaimento vira um `Transformed` com o deslocamento desde
 * o quadro anterior, então a conversão pixel → mundo continua só no ViewModel.
 */
internal class ViewportMotion(private val scope: CoroutineScope, private val decay: DecayAnimationSpec<Offset>) {
    private var job: Job? = null

    fun stop() {
        job?.cancel()
        job = null
    }

    fun fling(velocity: Velocity, onEvent: (GraphUiEvent) -> Unit) = launch {
        var previous = Offset.Zero
        Animatable(Offset.Zero, Offset.VectorConverter).animateDecay(Offset(velocity.x, velocity.y), decay) {
            onEvent(ViewportEvent.Transformed(panPx = value - previous, zoom = 1f, centroidPx = Offset.Zero))
            previous = value
        }
    }

    /** Roda [block] como o movimento atual, parando o anterior. */
    fun launch(block: suspend CoroutineScope.() -> Unit) {
        stop()
        job = scope.launch(block = block)
    }
}

@Composable
internal fun rememberViewportMotion(): ViewportMotion {
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Offset>()
    return remember(scope, decay) { ViewportMotion(scope, decay) }
}
