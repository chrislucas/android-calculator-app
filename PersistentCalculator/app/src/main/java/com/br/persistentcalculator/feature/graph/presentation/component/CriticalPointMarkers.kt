package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PlotPalette
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.viewport.ScreenMapper
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi
import kotlin.math.hypot

/** Tipos dos marcadores desenhados, na ordem de desenho (testes conferem a forma por tipo sem olhar pixels). */
internal val PlotMarkerTypes = SemanticsPropertyKey<List<CriticalPointType>>("PlotMarkerTypes")
internal var SemanticsPropertyReceiver.plotMarkerTypes by PlotMarkerTypes

/** Escala atual dos marcadores (0 a 1): os testes conferem a animação de entrada. */
internal val PlotMarkerScale = SemanticsPropertyKey<Float>("PlotMarkerScale")
internal var SemanticsPropertyReceiver.plotMarkerScale by PlotMarkerScale

/** Medidas dos marcadores: [radiusPx] do desenho, [haloPx] do contorno no fundo, [hitRadiusPx] do toque (24 dp, alvo de 48 dp). */
internal data class MarkerStyle(val radiusPx: Float, val haloPx: Float, val outlinePx: Float, val hitRadiusPx: Float, val halo: Color)

/**
 * Pontos notáveis sobre as curvas (spec 12, R1.3). A cor é a da função (na interseção, preenchimento da primeira e contorno
 * da segunda), e a **forma** diz o tipo, porque a cor não pode ser a única pista (D4): círculo = raiz, triângulo para cima =
 * máximo, triângulo para baixo = mínimo, losango = interseção. Um halo na cor do fundo separa o marcador da curva. Pontos
 * fora da área visível não são desenhados.
 */
internal fun DrawScope.drawCriticalPoints(
    points: List<CriticalPointUi>,
    mapper: ScreenMapper,
    colors: List<Color>,
    style: MarkerStyle,
    scale: Float,
) {
    if (scale <= 0f) return
    visibleMarkers(points, mapper, size.width, size.height).forEach { (point, center) ->
        val fill = colors[point.colorIndexes.firstOrNull().orZero().mod(colors.size)]
        val outline = point.colorIndexes.getOrNull(1)?.let { colors[it.mod(colors.size)] }
        drawMarker(point.type, center, style.radiusPx * scale, fill, style.halo, style.haloPx * scale, outline, style.outlinePx * scale)
    }
}

/** Marcadores dentro do canvas, com a posição em pixels. */
internal fun visibleMarkers(
    points: List<CriticalPointUi>,
    mapper: ScreenMapper,
    widthPx: Float,
    heightPx: Float,
): List<Pair<CriticalPointUi, Offset>> = points.mapNotNull { point ->
    val center = Offset(mapper.toScreenX(point.x).toFloat(), mapper.toScreenY(point.y).toFloat())
    (point to center).takeIf { center.x in 0f..widthPx && center.y in 0f..heightPx }
}

/** O marcador mais perto do toque em [position], se estiver a até [hitRadiusPx]. */
internal fun tappedPoint(
    points: List<CriticalPointUi>,
    mapper: ScreenMapper,
    position: Offset,
    hitRadiusPx: Float,
    widthPx: Float,
    heightPx: Float,
): CriticalPointUi? = visibleMarkers(points, mapper, widthPx, heightPx)
    .map { (point, center) -> point to hypot(center.x - position.x, center.y - position.y) }
    .filter { (_, distance) -> distance <= hitRadiusPx }
    .minByOrNull { (_, distance) -> distance }
    ?.first

private fun DrawScope.drawMarker(
    type: CriticalPointType,
    center: Offset,
    radius: Float,
    fill: Color,
    halo: Color,
    haloWidth: Float,
    outline: Color?,
    outlineWidth: Float,
) {
    if (type == CriticalPointType.ROOT) {
        drawCircle(halo, radius + haloWidth, center)
        drawCircle(fill, radius, center)
        return
    }
    val path = markerPath(type, center, radius)
    drawPath(path, halo, style = Stroke(width = haloWidth * 2))
    drawPath(path, fill)
    outline?.let { drawPath(path, it, style = Stroke(width = outlineWidth)) }
}

/** Triângulos e losango um pouco maiores que o círculo, para terem a mesma área aparente. */
private fun markerPath(type: CriticalPointType, center: Offset, radius: Float): Path = Path().apply {
    val r = radius * MarkerGeometry.POLYGON_SCALE
    val (x, y) = center
    when (type) {
        CriticalPointType.MAXIMUM -> {
            moveTo(x, y - r)
            lineTo(x + r, y + r * MarkerGeometry.TRIANGLE_BASE)
            lineTo(x - r, y + r * MarkerGeometry.TRIANGLE_BASE)
        }

        CriticalPointType.MINIMUM -> {
            moveTo(x, y + r)
            lineTo(x + r, y - r * MarkerGeometry.TRIANGLE_BASE)
            lineTo(x - r, y - r * MarkerGeometry.TRIANGLE_BASE)
        }

        CriticalPointType.INTERSECTION, CriticalPointType.ROOT -> {
            moveTo(x, y - r)
            lineTo(x + r, y)
            lineTo(x, y + r)
            lineTo(x - r, y)
        }
    }
    close()
}

private fun Int?.orZero() = this ?: 0

private object MarkerGeometry {
    const val POLYGON_SCALE = 1.3f
    const val TRIANGLE_BASE = 0.7f
    const val SCALE_ANIMATION_MILLIS = 250
}

/**
 * Escala de entrada dos marcadores (R1.3): 0 → 1 quando a análise aparece (ligar **Analisar**, função editada, modo de
 * ângulo trocado). Reanálises com o gráfico só deslocado não repetem a animação. Com "Remover animações" do sistema, a
 * escala chega a 1 no primeiro quadro (o `Animatable` respeita a `MotionDurationScale`).
 */
@Composable
internal fun rememberMarkerScale(isShown: Boolean): Float {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(isShown) {
        if (isShown) {
            scale.snapTo(0f)
            scale.animateTo(1f, tween(MarkerGeometry.SCALE_ANIMATION_MILLIS, easing = FastOutSlowInEasing))
        } else {
            scale.snapTo(0f)
        }
    }
    return scale.value
}

/** A forma do marcador em tamanho de ícone, para a lista de pontos e o cartão repetirem a pista visual do gráfico. */
@Composable
internal fun MarkerIcon(point: CriticalPointUi, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    val colors = PlotPalette.colorsFor(CalculatorTheme.colors.background)
    val halo = CalculatorTheme.colors.overlaySurface
    Canvas(modifier.size(size)) {
        val fill = colors[point.colorIndexes.firstOrNull().orZero().mod(colors.size)]
        val outline = point.colorIndexes.getOrNull(1)?.let { colors[it.mod(colors.size)] }
        val radius = this.size.minDimension / 2 / MarkerGeometry.POLYGON_SCALE
        drawMarker(point.type, center, radius, fill, halo, haloWidth = 0f, outline, outlineWidth = 2.dp.toPx())
    }
}

/** As quatro formas lado a lado: raiz, máximo, mínimo e interseção (preenchida com f₁, contorno de f₂). */
@PreviewLightDark
@Composable
private fun MarkerIconPreview() {
    PersistentCalculatorTheme {
        Row(
            modifier = Modifier.background(CalculatorTheme.colors.background).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            listOf(
                CriticalPointUi(CriticalPointType.ROOT, 0.0, 0.0, listOf(0)),
                CriticalPointUi(CriticalPointType.MAXIMUM, 0.0, 0.0, listOf(1)),
                CriticalPointUi(CriticalPointType.MINIMUM, 0.0, 0.0, listOf(2)),
                CriticalPointUi(CriticalPointType.INTERSECTION, 0.0, 0.0, listOf(0, 1)),
            ).forEach { MarkerIcon(it, size = 24.dp) }
        }
    }
}
