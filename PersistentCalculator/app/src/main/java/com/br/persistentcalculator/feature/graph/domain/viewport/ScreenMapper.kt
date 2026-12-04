package com.br.persistentcalculator.feature.graph.domain.viewport

import com.br.persistentcalculator.feature.graph.domain.model.Viewport

/**
 * Converte mundo ↔ tela (spec 10, R2.3). A tela tem origem no canto superior esquerdo e `y` para baixo, por isso o eixo
 * `y` é invertido. Tamanho ≤ 0 (primeiro quadro, antes do layout) vale como 1 px, para nunca dividir por zero.
 */
class ScreenMapper(val viewport: Viewport, widthPx: Int, heightPx: Int) {
    private val width = widthPx.coerceAtLeast(1).toDouble()
    private val height = heightPx.coerceAtLeast(1).toDouble()

    fun toScreenX(x: Double): Double = (x - viewport.xMin) / viewport.width * width

    fun toScreenY(y: Double): Double = (viewport.yMax - y) / viewport.height * height

    fun toWorldX(screenX: Double): Double = viewport.xMin + screenX / width * viewport.width

    fun toWorldY(screenY: Double): Double = viewport.yMax - screenY / height * viewport.height
}
