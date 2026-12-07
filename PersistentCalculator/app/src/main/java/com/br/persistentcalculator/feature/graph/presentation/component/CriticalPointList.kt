package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PlotPalette
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.presentation.state.AnalysisUi
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionPointsUi

/** Lista de pontos (spec 12, R1.5) numa *bottom sheet*; tocar num item fecha a folha e centraliza o gráfico no ponto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CriticalPointListSheet(analysis: AnalysisUi, onPointClick: (CriticalPointUi) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CalculatorTheme.colors.overlaySurface,
    ) {
        CriticalPointListContent(analysis, onPointClick)
    }
}

/**
 * Os mesmos pontos dos marcadores, em texto: agrupados por função (`f₁`, `f₂`…), interseções por último. É a alternativa
 * acessível aos marcadores: cada item é lido como "Raiz de função 1: x igual a −2, y igual a 0". Função com mais de 50
 * pontos mostra o aviso de truncamento (R1.6). As tags dos itens seguem a ordem de [AnalysisUi.allPoints].
 */
@Composable
internal fun CriticalPointListContent(analysis: AnalysisUi, onPointClick: (CriticalPointUi) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier.fillMaxWidth().testTag(SemanticsTags.GRAPH_POINT_LIST)) {
        item(key = "title") {
            Text(
                text = stringResource(R.string.graph_points_title),
                style = MaterialTheme.typography.titleMedium,
                color = CalculatorTheme.colors.content,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
            )
        }
        if (analysis.allPoints.isEmpty() && analysis.functions.none { it.isTruncated }) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.graph_points_empty),
                    color = CalculatorTheme.colors.contentMuted,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp).testTag(SemanticsTags.GRAPH_POINTS_EMPTY),
                )
            }
        }
        var index = 0
        analysis.functions.filter { it.points.isNotEmpty() || it.isTruncated }.forEach { function ->
            functionGroup(function, firstIndex = index, onPointClick)
            index += function.points.size
        }
        if (analysis.intersections.isNotEmpty()) {
            item(key = "intersections") { GroupHeader(stringResource(R.string.graph_points_intersections), colorIndex = null) }
            analysis.intersections.forEachIndexed { offset, point ->
                item(key = "intersection_$offset") { PointRow(point, index + offset, onPointClick) }
            }
        }
        item(key = "bottom") { Spacer(Modifier.heightIn(min = 24.dp)) }
    }
}

private fun LazyListScope.functionGroup(function: FunctionPointsUi, firstIndex: Int, onPointClick: (CriticalPointUi) -> Unit) {
    item(key = "header_${function.functionId}") { GroupHeader(functionLabel(function.labelNumber), function.colorIndex) }
    if (function.isTruncated) {
        item(key = "truncated_${function.functionId}") {
            Text(
                text = stringResource(R.string.graph_points_truncated),
                color = CalculatorTheme.colors.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp).testTag(SemanticsTags.GRAPH_POINTS_TRUNCATED),
            )
        }
    }
    function.points.forEachIndexed { offset, point ->
        item(key = "${function.functionId}_$offset") { PointRow(point, firstIndex + offset, onPointClick) }
    }
}

@Composable
private fun GroupHeader(title: String, colorIndex: Int?) {
    val colors = PlotPalette.colorsFor(CalculatorTheme.colors.background)
    Row(
        modifier = Modifier.padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 4.dp).semantics(mergeDescendants = true) {
            heading()
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        colorIndex?.let {
            Box(Modifier.size(10.dp).background(colors[it.mod(colors.size)], CircleShape))
            Spacer(Modifier.width(8.dp))
        }
        Text(title, style = MaterialTheme.typography.labelLarge, color = CalculatorTheme.colors.contentMuted)
    }
}

@Composable
private fun PointRow(point: CriticalPointUi, index: Int, onPointClick: (CriticalPointUi) -> Unit) {
    val formatter = rememberPointFormatter()
    val x = pointValueText(point.x, formatter)
    val y = pointValueText(point.y, formatter)
    val description = pointDescription(point, x, y)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) { onPointClick(point) }
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = 24.dp)
            .testTag(SemanticsTags.GRAPH_POINT_ITEM_PREFIX + index),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MarkerIcon(point, Modifier.clearAndSetSemantics {})
        val type = if (point.type == CriticalPointType.INTERSECTION) pointFunctionsLabel(point) else pointTypeName(point.type)
        Text(
            text = type,
            color = CalculatorTheme.colors.content,
            modifier = Modifier.padding(start = 12.dp).weight(1f).clearAndSetSemantics {},
        )
        Text(
            text = stringResource(R.string.graph_point_coordinates, x, y),
            color = CalculatorTheme.colors.content,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@PreviewLightDark
@Composable
private fun CriticalPointListPreview() {
    val parabola = listOf(
        CriticalPointUi(CriticalPointType.ROOT, -2.0, 0.0, listOf(0)),
        CriticalPointUi(CriticalPointType.MINIMUM, 0.0, -4.0, listOf(0)),
        CriticalPointUi(CriticalPointType.ROOT, 2.0, 0.0, listOf(0)),
    )
    val analysis = AnalysisUi(
        functions = listOf(
            FunctionPointsUi("a", 0, parabola, isTruncated = false),
            FunctionPointsUi("b", 1, listOf(CriticalPointUi(CriticalPointType.ROOT, 0.0, 0.0, listOf(1))), isTruncated = true),
        ),
        intersections = listOf(
            CriticalPointUi(CriticalPointType.INTERSECTION, -1.5615528128, -1.5615528128, listOf(0, 1)),
            CriticalPointUi(CriticalPointType.INTERSECTION, 2.5615528128, 2.5615528128, listOf(0, 1)),
        ),
    )
    PersistentCalculatorTheme {
        Surface(color = CalculatorTheme.colors.overlaySurface) { CriticalPointListContent(analysis, onPointClick = {}) }
    }
}
