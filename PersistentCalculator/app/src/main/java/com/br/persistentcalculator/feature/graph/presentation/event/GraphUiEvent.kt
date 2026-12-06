package com.br.persistentcalculator.feature.graph.presentation.event

import androidx.compose.ui.geometry.Offset
import com.br.persistentcalculator.feature.graph.domain.model.Viewport

/** Intenções da tela de gráficos, em famílias (arquitetura §4). Posições em pixels do canvas. */
sealed interface GraphUiEvent {
    sealed interface FunctionEvent : GraphUiEvent {
        data object AddClicked : FunctionEvent

        data class TextChanged(val id: String, val text: String) : FunctionEvent

        data class VisibilityToggled(val id: String) : FunctionEvent

        data class RemoveClicked(val id: String) : FunctionEvent
    }

    sealed interface ViewportEvent : GraphUiEvent {
        data class CanvasSized(val widthPx: Int, val heightPx: Int) : ViewportEvent

        /** Um quadro do gesto (arrastar, pinça ou inércia): [panPx] já acumulado desde o quadro anterior. */
        data class Transformed(val panPx: Offset, val zoom: Float, val centroidPx: Offset) : ViewportEvent

        /** Quadro de uma animação de viewport pedida por `AnimateViewportTo`. */
        data class AnimationFrame(val viewport: Viewport) : ViewportEvent

        data class DoubleTapped(val positionPx: Offset) : ViewportEvent

        data object ZoomInClicked : ViewportEvent

        data object ZoomOutClicked : ViewportEvent

        data object FitClicked : ViewportEvent

        data class AccessibilityPan(val direction: PanDirection) : ViewportEvent
    }

    sealed interface TraceEvent : GraphUiEvent {
        data class Started(val positionPx: Offset) : TraceEvent

        data class Moved(val positionPx: Offset) : TraceEvent

        data object Ended : TraceEvent
    }

    sealed interface ModeEvent : GraphUiEvent {
        data object AngleModeToggled : ModeEvent
    }
}

/** Direção das ações de acessibilidade "mover" (R6.2): a janela anda para lá (LEFT mostra `x` menores). */
enum class PanDirection { LEFT, RIGHT, UP, DOWN }
