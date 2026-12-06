package com.br.persistentcalculator.core.designsystem.reveal

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.isSpecified
import kotlin.math.hypot
import kotlin.math.max

/**
 * Converte o centro do círculo de coordenadas da **raiz** para as do host e o mantém dentro dele (spec 13, R4.1).
 *
 * - [originInRoot] não especificado: centro do host.
 * - Ponto fora do host: preso à borda mais próxima, para o círculo nascer numa parte visível.
 */
internal fun resolveRevealOrigin(originInRoot: Offset, hostPositionInRoot: Offset, hostSize: Size): Offset {
    if (!originInRoot.isSpecified) return hostSize.center
    val local = originInRoot - hostPositionInRoot
    return Offset(x = local.x.coerceIn(0f, hostSize.width), y = local.y.coerceIn(0f, hostSize.height))
}

/**
 * Menor raio que faz o círculo centrado em [origin] cobrir o retângulo [size]: a distância até o canto mais distante
 * (spec 13, R4.2). Retângulo e círculo são convexos, então cobrir os quatro cantos cobre tudo. Com o raio exato, o
 * círculo termina de cobrir a tela no fim da animação, sem tempo parado.
 *
 * Espera [origin] dentro do retângulo ([resolveRevealOrigin]), por isso as diferenças não precisam de valor absoluto.
 */
internal fun calculateRevealRadius(origin: Offset, size: Size): Float {
    val toRight = size.width - origin.x
    val toBottom = size.height - origin.y
    return max(
        max(hypot(origin.x, origin.y), hypot(toRight, origin.y)),
        max(hypot(origin.x, toBottom), hypot(toRight, toBottom)),
    )
}
