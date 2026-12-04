package com.br.persistentcalculator.feature.history.presentation.lineage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBeige
import com.br.persistentcalculator.core.designsystem.theme.CalculatorPurple
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.feature.history.presentation.component.HistoryFormats
import com.br.persistentcalculator.feature.history.presentation.component.rememberHistoryFormats
import java.math.BigDecimal

private object TimelineLayout {
    val ROW_MIN_HEIGHT = 56.dp
    val RAIL_WIDTH = 24.dp
    val LINE_WIDTH = 2.dp
    val DOT_SIZE = 12.dp
    val CURRENT_DOT_SIZE = 16.dp
    val SECONDARY_TEXT = Color(0xFF9E9E9E)
}

/** Onde o nó fica na linha do tempo: decide se a linha sai por cima, por baixo ou pelos dois lados. */
internal enum class TimelinePosition { FIRST, MIDDLE, LAST, ONLY }

/**
 * Um nó da linha do tempo vertical da cadeia (spec 08, R2.1): trilho com bolinha à esquerda, expressão e resultado.
 * A atual ([isCurrent]) fica em destaque e não é clicável; as outras abrem a própria cadeia em [onClick].
 */
@Composable
internal fun LineageTimelineNode(
    node: LineageNodeUi,
    position: TimelinePosition,
    isCurrent: Boolean,
    formats: HistoryFormats,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val currentLabel = stringResource(R.string.lineage_current)
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.lineage_open), onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = TimelineLayout.ROW_MIN_HEIGHT)
            .then(clickModifier)
            .semantics(mergeDescendants = true) { if (isCurrent) stateDescription = currentLabel }
            .padding(horizontal = 16.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TimelineRail(position = position, isCurrent = isCurrent)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
                .then(
                    if (isCurrent) {
                        Modifier.background(CalculatorPurple.copy(alpha = 0.16f), RoundedCornerShape(8.dp)).padding(12.dp)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Text(
                text = formats.numbers.formatExpression(node.expression),
                color = if (isCurrent) Color.White else TimelineLayout.SECONDARY_TEXT,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.history_result, formats.numbers.formatResult(node.result)),
                color = if (isCurrent) CalculatorPurple else Color.White,
                style = if (isCurrent) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Linha vertical (cortada em cima no primeiro e embaixo no último) com a bolinha no meio. */
@Composable
private fun TimelineRail(position: TimelinePosition, isCurrent: Boolean) {
    val lineColor = CalculatorBeige.copy(alpha = 0.5f)
    Box(modifier = Modifier.width(TimelineLayout.RAIL_WIDTH).fillMaxHeight(), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            val hasTop = position == TimelinePosition.MIDDLE || position == TimelinePosition.LAST
            val hasBottom = position == TimelinePosition.MIDDLE || position == TimelinePosition.FIRST
            Box(Modifier.width(TimelineLayout.LINE_WIDTH).weight(1f).background(if (hasTop) lineColor else Color.Transparent))
            Box(Modifier.width(TimelineLayout.LINE_WIDTH).weight(1f).background(if (hasBottom) lineColor else Color.Transparent))
        }
        Box(
            modifier = Modifier
                .size(if (isCurrent) TimelineLayout.CURRENT_DOT_SIZE else TimelineLayout.DOT_SIZE)
                .background(if (isCurrent) CalculatorPurple else CalculatorBeige, CircleShape),
        )
    }
}

/** Posição de [index] numa linha do tempo de [size] nós. */
internal fun timelinePosition(index: Int, size: Int): TimelinePosition = when {
    size == 1 -> TimelinePosition.ONLY
    index == 0 -> TimelinePosition.FIRST
    index == size - 1 -> TimelinePosition.LAST
    else -> TimelinePosition.MIDDLE
}

private object TimelinePreviewData {
    val ROOT = LineageNodeUi("1", "2+3", BigDecimal(5))
    val CURRENT = LineageNodeUi("2", "5×4", BigDecimal(20))
}

@Preview
@Composable
private fun LineageTimelinePreview() {
    PersistentCalculatorTheme {
        val formats = rememberHistoryFormats()
        Column(Modifier.background(CalculatorBackground)) {
            LineageTimelineNode(TimelinePreviewData.ROOT, TimelinePosition.FIRST, isCurrent = false, formats, tag = "root", onClick = {})
            LineageTimelineNode(TimelinePreviewData.CURRENT, TimelinePosition.LAST, isCurrent = true, formats, tag = "current")
        }
    }
}
