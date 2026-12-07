package com.br.persistentcalculator.feature.graph.presentation.event

import androidx.compose.ui.geometry.Offset
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi

/** Intenções da tela de gráficos, em famílias (arquitetura §4). Posições em pixels do canvas. */
sealed interface GraphUiEvent {
    sealed interface FunctionEvent : GraphUiEvent {
        data object AddClicked : FunctionEvent

        data class TextChanged(val id: String, val text: String) : FunctionEvent

        data class VisibilityToggled(val id: String) : FunctionEvent

        data class RemoveClicked(val id: String) : FunctionEvent

        /** **Limpar gráficos** (spec 12, R3.4): pede confirmação antes de apagar. */
        data object ClearAllClicked : FunctionEvent

        data object ClearAllConfirmed : FunctionEvent

        data object ClearAllDismissed : FunctionEvent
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

    /** Pontos notáveis (spec 12, R1). */
    sealed interface AnalysisEvent : GraphUiEvent {
        data object Toggled : AnalysisEvent

        /** Toque a até 24 dp de um marcador (a tela faz o *hit test*). */
        data class PointTapped(val point: CriticalPointUi) : AnalysisEvent

        data object PointCardDismissed : AnalysisEvent

        /** Item da lista de pontos: centraliza o viewport no ponto, com animação. */
        data class PointListItemClicked(val point: CriticalPointUi) : AnalysisEvent
    }

    /** Tabela de valores (spec 12, R2). */
    sealed interface TableEvent : GraphUiEvent {
        data object Opened : TableEvent

        data object Dismissed : TableEvent

        data class StartChanged(val text: String) : TableEvent

        data class StepChanged(val text: String) : TableEvent
    }
}

/** Direção das ações de acessibilidade "mover" (R6.2): a janela anda para lá (LEFT mostra `x` menores). */
enum class PanDirection { LEFT, RIGHT, UP, DOWN }
