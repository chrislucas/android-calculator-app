package com.br.persistentcalculator.feature.graph.presentation.effect

import androidx.annotation.StringRes
import com.br.persistentcalculator.feature.graph.domain.model.Viewport

sealed interface GraphUiEffect {
    /** A tela anima do viewport atual até [target] (300 ms) e devolve cada quadro em `AnimationFrame`. */
    data class AnimateViewportTo(val target: Viewport) : GraphUiEffect

    data class ShowMessage(@param:StringRes val messageRes: Int) : GraphUiEffect
}
