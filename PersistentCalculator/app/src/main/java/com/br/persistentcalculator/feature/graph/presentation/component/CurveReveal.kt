package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi

/**
 * Traçado progressivo (R3.1): cada `(função, revision)` é revelado da esquerda para a direita em [DRAW_ANIMATION_MILLIS].
 * Mover o viewport traz amostras novas com a mesma `revision` e não repete a animação; as revisões já reveladas ficam em
 * [revealed] (salvo com a tela), então girar o aparelho também não repete. `animate` respeita a escala de animação do
 * sistema: com "Remover animações", a curva sai inteira no primeiro quadro (R3.4).
 */
@Stable
internal class CurveReveal(private val revealed: HashMap<String, Int>) {
    private val inProgress = mutableStateMapOf<String, Pair<Int, Float>>()

    fun fraction(plot: PlotUi): Float = when {
        revealed[plot.functionId] == plot.revision -> 1f
        else -> inProgress[plot.functionId]?.takeIf { it.first == plot.revision }?.second ?: 0f
    }

    suspend fun reveal(functionId: String, revision: Int) {
        if (revealed[functionId] == revision) return
        animate(0f, 1f, animationSpec = tween(DRAW_ANIMATION_MILLIS, easing = FastOutSlowInEasing)) { value, _ ->
            inProgress[functionId] = revision to value
        }
        revealed[functionId] = revision
        inProgress.remove(functionId)
    }

    companion object {
        const val DRAW_ANIMATION_MILLIS = 800
    }
}

/** Uma animação por função visível, reiniciada quando a `revision` dela muda. */
@Composable
internal fun rememberCurveReveal(plots: List<PlotUi>): CurveReveal {
    val revealed = rememberSaveable { HashMap<String, Int>() }
    val reveal = remember(revealed) { CurveReveal(revealed) }
    plots.forEach { plot ->
        key(plot.functionId) {
            LaunchedEffect(plot.revision) { reveal.reveal(plot.functionId, plot.revision) }
        }
    }
    return reveal
}
