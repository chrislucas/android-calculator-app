package com.br.persistentcalculator.feature.history.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorPurple
import com.br.persistentcalculator.core.designsystem.theme.CalculatorRed
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.history.presentation.state.OperationItemUi
import java.math.BigDecimal
import java.time.LocalTime

private object ItemLayout {
    val MIN_HEIGHT = 64.dp
    val SECONDARY_TEXT = Color(0xFF9E9E9E)
    const val RESULT_TEXT_SP = 22
}

/**
 * Linha do histórico (R1.2): expressão e resultado no locale, hora e, se for continuação, um ícone com descrição falada.
 * Tocar abre o detalhe; deslizar para qualquer lado exclui (R3.1). A exclusão também é uma ação de acessibilidade, porque o
 * gesto de deslizar não chega ao TalkBack.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OperationItem(
    item: OperationItemUi,
    formats: HistoryFormats,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { DeleteBackground() },
        onDismiss = { onDelete() },
        modifier = modifier,
    ) {
        ItemBody(item = item, formats = formats, onClick = onClick, onDelete = onDelete)
    }
}

@Composable
private fun ItemBody(item: OperationItemUi, formats: HistoryFormats, onClick: () -> Unit, onDelete: () -> Unit) {
    val deleteLabel = stringResource(R.string.history_delete)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CalculatorBackground)
            .heightIn(min = ItemLayout.MIN_HEIGHT)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.history_open_detail), onClick = onClick)
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(deleteLabel) {
                        onDelete()
                        true
                    },
                )
            }
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(SemanticsTags.HISTORY_ITEM_PREFIX + item.id),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formats.numbers.formatExpression(item.expression),
                color = ItemLayout.SECONDARY_TEXT,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.history_result, formats.numbers.formatResult(item.result)),
                color = Color.White,
                fontSize = ItemLayout.RESULT_TEXT_SP.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(text = formats.time.format(item.time), color = ItemLayout.SECONDARY_TEXT)
            if (item.childCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.history_child_count, item.childCount, item.childCount),
                    color = CalculatorPurple,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.testTag(SemanticsTags.HISTORY_ITEM_CHILD_COUNT),
                )
            }
            if (item.isContinuation) {
                Icon(
                    painter = painterResource(R.drawable.ic_link),
                    contentDescription = stringResource(R.string.history_continuation),
                    tint = CalculatorPurple,
                    modifier = Modifier.size(20.dp).testTag(SemanticsTags.HISTORY_ITEM_CONTINUATION),
                )
            }
        }
    }
}

@Composable
private fun DeleteBackground() {
    Box(
        modifier = Modifier.fillMaxSize().background(CalculatorRed).padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(painter = painterResource(R.drawable.ic_delete), contentDescription = null, tint = Color.White)
    }
}

private object ItemPreviewData {
    val ROOT = OperationItemUi("1", "1.5+2", BigDecimal("3.5"), LocalTime.of(9, 41), isContinuation = false, childCount = 2)
    val CONTINUATION = OperationItemUi("2", "3.5×1000000", BigDecimal("3500000"), LocalTime.of(9, 42), isContinuation = true)
}

@Preview
@Composable
private fun OperationItemPreview() {
    PersistentCalculatorTheme {
        OperationItem(ItemPreviewData.ROOT, rememberHistoryFormats(), onClick = {}, onDelete = {})
    }
}

@Preview(locale = "pt-rBR")
@Composable
private fun OperationItemContinuationPreview() {
    PersistentCalculatorTheme {
        OperationItem(ItemPreviewData.CONTINUATION, rememberHistoryFormats(), onClick = {}, onDelete = {})
    }
}
