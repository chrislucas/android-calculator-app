package com.br.persistentcalculator.feature.graph.presentation.component

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.core.ui.format.listText
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.AnalysisEvent
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi
import java.math.BigDecimal
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Cartão do ponto tocado (spec 12, R1.4): tipo, função(ões), `x` e `y` com até 12 algarismos significativos e a ação
 * **Copiar** (`(x, y)` no formato do locale). É uma região viva: o TalkBack lê o ponto quando o cartão abre. [onCopy]
 * deixa a tela confirmar a cópia nas versões sem o aviso do sistema.
 */
@Composable
internal fun CriticalPointCard(
    point: CriticalPointUi,
    onEvent: (GraphUiEvent) -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberPointFormatter()
    val x = pointValueText(point.x, formatter)
    val y = pointValueText(point.y, formatter)
    val description = pointDescription(point, x, y)
    val copyText = stringResource(R.string.graph_point_coordinates, x, y)
    val clipLabel = pointTypeName(point.type)
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Surface(
        modifier = modifier.widthIn(max = 320.dp).testTag(SemanticsTags.GRAPH_POINT_CARD),
        shape = RoundedCornerShape(12.dp),
        color = CalculatorTheme.colors.overlaySurface,
        contentColor = CalculatorTheme.colors.content,
    ) {
        Column(Modifier.padding(start = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics {
                        contentDescription = description
                        liveRegion = LiveRegionMode.Polite
                    },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MarkerIcon(point)
                        Text(
                            text = stringResource(R.string.graph_point_title, pointTypeName(point.type), pointFunctionsLabel(point)),
                            fontSize = 15.sp,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Text(stringResource(R.string.graph_trace_x, x), fontSize = 14.sp)
                    Text(stringResource(R.string.graph_trace_y, y), fontSize = 14.sp)
                }
                IconButton(
                    onClick = { onEvent(AnalysisEvent.PointCardDismissed) },
                    modifier = Modifier.size(48.dp).testTag(SemanticsTags.GRAPH_POINT_CLOSE),
                ) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.cd_close_point))
                }
            }
            TextButton(
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipData.newPlainText(clipLabel, copyText).toClipEntry())
                        onCopy()
                    }
                },
                modifier = Modifier.testTag(SemanticsTags.GRAPH_POINT_COPY),
            ) {
                Icon(painterResource(R.drawable.ic_copy), contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    stringResource(R.string.graph_point_copy),
                    color = CalculatorTheme.colors.accent,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
internal fun rememberPointFormatter(): NumberFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { NumberFormatter(locale) }
}

/**
 * Coordenada com até 12 algarismos significativos e os separadores do locale. Resto numérico em volta de zero (o `x` de uma
 * raiz em 0 sai como `1E−17`) vira `0`.
 */
internal fun pointValueText(value: Double, formatter: NumberFormatter): String =
    formatter.formatResult(BigDecimal.valueOf(if (abs(value) < PointFormat.ZERO_BELOW) 0.0 else value))

@Composable
internal fun pointTypeName(type: CriticalPointType): String = stringResource(
    when (type) {
        CriticalPointType.ROOT -> R.string.graph_point_root
        CriticalPointType.MAXIMUM -> R.string.graph_point_maximum
        CriticalPointType.MINIMUM -> R.string.graph_point_minimum
        CriticalPointType.INTERSECTION -> R.string.graph_point_intersection
    },
)

/** `f₁`, ou `f₁ ∩ f₂` na interseção. */
@Composable
internal fun pointFunctionsLabel(point: CriticalPointUi): String {
    val labels = point.labelNumbers.map { functionLabel(it) }
    return if (labels.size == 2) stringResource(R.string.graph_point_intersection_label, labels[0], labels[1]) else listText(labels)
}

/** O que o TalkBack lê: "Mínimo de função 1: x igual a 0, y igual a −4". */
@Composable
internal fun pointDescription(point: CriticalPointUi, x: String, y: String): String {
    val names = point.labelNumbers.map { stringResource(R.string.graph_function_name, it) }
    val functions = if (names.size == 2) stringResource(R.string.graph_point_and, names[0], names[1]) else listText(names)
    return stringResource(R.string.cd_graph_point, pointTypeName(point.type), functions, x, y)
}

private object PointFormat {
    const val ZERO_BELOW = 1e-12
}

@PreviewLightDark
@Composable
private fun CriticalPointCardPreview() {
    PersistentCalculatorTheme {
        CriticalPointCard(CriticalPointUi(CriticalPointType.MINIMUM, 0.0, -4.0, listOf(0)), onEvent = {}, onCopy = {})
    }
}

@PreviewLightDark
@Composable
private fun CriticalPointCardIntersectionPreview() {
    PersistentCalculatorTheme {
        CriticalPointCard(
            CriticalPointUi(CriticalPointType.INTERSECTION, 2.5615528128088303, 2.5615528128088303, listOf(0, 1)),
            onEvent = {},
            onCopy = {},
        )
    }
}
