package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.core.ui.format.listText
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.event.PanDirection
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi

/**
 * Descrição resumida do gráfico (R6.1): as funções desenhadas e as faixas visíveis de `x` e `y`, por exemplo "Gráfico com 2
 * funções: função 1 igual a sin(x), função 2 igual a x^2. x de −10 a 10, y de −6 a 6".
 */
@Composable
internal fun plotDescription(functions: List<FunctionInputUi>, plots: List<PlotUi>, viewport: Viewport): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { NumberFormatter(locale) }
    val drawn = plots.mapNotNull { plot -> functions.firstOrNull { it.id == plot.functionId } }
    val (xMin, xMax, yMin, yMax) = listOf(viewport.xMin, viewport.xMax, viewport.yMin, viewport.yMax).map {
        plotValueText(it, formatter).orEmpty()
    }
    if (drawn.isEmpty()) return stringResource(R.string.cd_graph_empty, xMin, xMax, yMin, yMax)
    val names = listText(drawn.map { stringResource(R.string.cd_function_equals, it.labelNumber.toString(), it.text) })
    return pluralStringResource(R.plurals.cd_graph_summary, drawn.size, drawn.size, names, xMin, xMax, yMin, yMax)
}

/** Alternativa acessível aos gestos (R6.2): aproximar, afastar, mover nas quatro direções e enquadrar. */
@Composable
internal fun plotAccessibilityActions(onEvent: (GraphUiEvent) -> Unit): List<CustomAccessibilityAction> {
    fun action(label: String, event: GraphUiEvent) = CustomAccessibilityAction(label) {
        onEvent(event)
        true
    }
    return listOf(
        action(stringResource(R.string.cd_zoom_in), ViewportEvent.ZoomInClicked),
        action(stringResource(R.string.cd_zoom_out), ViewportEvent.ZoomOutClicked),
        action(stringResource(R.string.cd_pan_left), ViewportEvent.AccessibilityPan(PanDirection.LEFT)),
        action(stringResource(R.string.cd_pan_right), ViewportEvent.AccessibilityPan(PanDirection.RIGHT)),
        action(stringResource(R.string.cd_pan_up), ViewportEvent.AccessibilityPan(PanDirection.UP)),
        action(stringResource(R.string.cd_pan_down), ViewportEvent.AccessibilityPan(PanDirection.DOWN)),
        action(stringResource(R.string.cd_fit), ViewportEvent.FitClicked),
    )
}
