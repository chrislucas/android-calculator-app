package com.br.persistentcalculator.core.designsystem.reveal

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.toSize
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import kotlin.coroutines.cancellation.CancellationException

internal object ThemeRevealTiming {
    /** Duração da revelação (spec 13, R4.3), a mesma da referência. */
    const val DURATION_MILLIS = 500
}

/** Para os testes verem a animação sem olhar pixels (como o `PlotRevealedFraction` da spec 11). */
internal val ThemeRevealRunning = SemanticsPropertyKey<Boolean>("ThemeRevealRunning")
internal var SemanticsPropertyReceiver.themeRevealRunning by ThemeRevealRunning

/** Raio atual ÷ raio final; 1 fora da animação. */
internal val ThemeRevealRadiusFraction = SemanticsPropertyKey<Float>("ThemeRevealRadiusFraction")
internal var SemanticsPropertyReceiver.themeRevealRadiusFraction by ThemeRevealRadiusFraction

/** Tema aplicado embaixo da foto (`CalculatorTheme.colors.isDark`). */
internal val ThemeIsDark = SemanticsPropertyKey<Boolean>("ThemeIsDark")
internal var SemanticsPropertyReceiver.themeIsDark by ThemeIsDark

/**
 * Revelação circular do tema novo (spec 13, R4; decisão D2). Em vez de compor o app duas vezes (a referência usa duas
 * camadas vivas com `movableContentOf`, o que aqui criaria um segundo `NavHost`), fotografa a tela no tema antigo,
 * troca o tema embaixo da foto e recorta a foto **fora** de um círculo que cresce a partir do botão tocado.
 *
 * Criado por [rememberCircularThemeReveal] e desenhado por [CircularThemeRevealHost].
 */
@Stable
class CircularThemeReveal internal constructor(
    internal val layer: GraphicsLayer,
    private val capture: suspend (GraphicsLayer) -> ImageBitmap,
) {
    /** Tema antigo, desenhado fora do círculo enquanto a animação roda. */
    internal var snapshot: ImageBitmap? by mutableStateOf(null)
        private set

    /** Centro do círculo em coordenadas do host, fixado no início para o círculo não pular. */
    internal var origin: Offset by mutableStateOf(Offset.Zero)
        private set

    internal val radius = Animatable(0f)

    internal var targetRadius: Float by mutableFloatStateOf(0f)
        private set

    /** Verdadeiro do toque ao fim da animação, inclusive enquanto a foto é tirada: um segundo toque é ignorado (R4.4). */
    var isRunning: Boolean by mutableStateOf(false)
        private set

    internal var hostPositionInRoot: Offset = Offset.Zero
    internal var hostSize: Size = Size.Zero

    internal val radiusFraction: Float
        get() = if (snapshot != null && targetRadius > 0f) radius.value / targetRadius else 1f

    /**
     * Fotografa o quadro atual, troca o tema ([switchTheme]) e abre o círculo a partir de [originInRoot] (centro do
     * botão, em coordenadas da raiz). Ignorado se já estiver rodando. Sem foto (falha ou host sem tamanho) troca sem
     * animação: o tema sempre muda. Com a escala de animação do sistema em 0, o `Animatable` vai direto ao fim (R4.5).
     */
    suspend fun run(originInRoot: Offset, switchTheme: () -> Unit) {
        if (isRunning) return
        isRunning = true
        try {
            val photo = takePhoto()
            if (photo == null) {
                switchTheme()
                return
            }
            origin = resolveRevealOrigin(originInRoot, hostPositionInRoot, hostSize)
            targetRadius = calculateRevealRadius(origin, hostSize)
            radius.snapTo(0f)
            // Foto e tema novo no mesmo quadro: o tema novo recompõe embaixo da foto e nada pisca.
            snapshot = photo
            switchTheme()
            radius.animateTo(targetRadius, tween(ThemeRevealTiming.DURATION_MILLIS, easing = FastOutSlowInEasing))
        } finally {
            // Fim, cancelamento ou falha: a foto (~10 MB numa tela 1080 × 2400) nunca fica presa.
            snapshot = null
            isRunning = false
        }
    }

    private suspend fun takePhoto(): ImageBitmap? {
        if (hostSize.width <= 0f || hostSize.height <= 0f) return null
        return try {
            capture(layer)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (boundary: Exception) {
            // Ex.: sem superfície de hardware. A troca acontece mesmo assim, sem o círculo.
            Log.w(TAG, "Falha ao fotografar a tela; trocando o tema sem animação", boundary)
            null
        }
    }

    private companion object {
        const val TAG = "CircularThemeReveal"
    }
}

/** [capture] é parâmetro para os testes (o Robolectric não tem superfície de hardware para a foto). */
@Composable
fun rememberCircularThemeReveal(): CircularThemeReveal = rememberCircularThemeReveal(capture = { it.toImageBitmap() })

@Composable
internal fun rememberCircularThemeReveal(capture: suspend (GraphicsLayer) -> ImageBitmap): CircularThemeReveal {
    val layer = rememberGraphicsLayer()
    return remember(layer) { CircularThemeReveal(layer, capture) }
}

/**
 * Desenha [content] gravando cada quadro no `GraphicsLayer` do [reveal] (de onde sai a foto) e, durante a animação, a
 * foto do tema antigo fora do círculo. Deve ficar **fora** do `Scaffold`, para o círculo cobrir também a área atrás das
 * barras do sistema (R4.1). A foto é só desenho, sem nós de semântica: o foco do leitor de tela fica no botão (R6.2).
 */
@Composable
fun CircularThemeRevealHost(reveal: CircularThemeReveal, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val path = remember { Path() }
    val isDark = CalculatorTheme.colors.isDark
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned {
                reveal.hostPositionInRoot = it.positionInRoot()
                reveal.hostSize = it.size.toSize()
            }
            .drawWithContent {
                reveal.layer.record { this@drawWithContent.drawContent() }
                drawLayer(reveal.layer)
                val oldTheme = reveal.snapshot ?: return@drawWithContent
                path.rewind()
                path.addOval(Rect(center = reveal.origin, radius = reveal.radius.value))
                clipPath(path, ClipOp.Difference) { drawImage(oldTheme) }
            }
            .semantics {
                themeRevealRunning = reveal.isRunning
                themeRevealRadiusFraction = reveal.radiusFraction
                themeIsDark = isDark
            }
            .testTag(SemanticsTags.THEME_REVEAL_HOST),
    ) {
        content()
    }
}
