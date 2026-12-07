package com.br.persistentcalculator.feature.history.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.DeleteEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.history.presentation.state.OperationDetailUi
import java.math.BigDecimal
import java.time.LocalDateTime

/**
 * Detalhe de uma operação (R2.1) numa *bottom sheet*: resultado completo, RPN, modo de ângulo, data/hora, copiar, excluir e,
 * desde a spec 08, continuar do resultado, editar a expressão e ver a cadeia.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OperationDetailSheet(detail: OperationDetailUi, onEvent: (HistoryUiEvent) -> Unit, modifier: Modifier = Modifier) {
    ModalBottomSheet(
        onDismissRequest = { onEvent(HistoryUiEvent.DetailDismissed) },
        modifier = modifier.testTag(SemanticsTags.HISTORY_DETAIL_SHEET),
    ) {
        OperationDetailContent(detail = detail, onEvent = onEvent)
    }
}

/** Corpo da *sheet*, separado para preview e para ser lido sem a janela da *sheet*. */
@Composable
internal fun OperationDetailContent(detail: OperationDetailUi, onEvent: (HistoryUiEvent) -> Unit) {
    val formats = rememberHistoryFormats()
    val angleMode = stringResource(
        when (detail.angleMode) {
            AngleMode.DEG -> R.string.history_angle_degrees
            AngleMode.RAD -> R.string.history_angle_radians
        },
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailField(
            R.string.history_detail_expression,
            formats.expressions.format(detail.expression),
            SemanticsTags.HISTORY_DETAIL_EXPRESSION,
        )
        DetailField(R.string.history_detail_result, formats.numbers.formatFullResult(detail.result), SemanticsTags.HISTORY_DETAIL_RESULT)
        DetailField(
            R.string.history_detail_rpn,
            formats.expressions.formatPostfix(detail.postfixNotation),
            SemanticsTags.HISTORY_DETAIL_RPN,
        )
        DetailField(R.string.history_detail_angle_mode, angleMode, SemanticsTags.HISTORY_DETAIL_ANGLE_MODE)
        DetailField(R.string.history_detail_date, formats.dateTime.format(detail.dateTime), SemanticsTags.HISTORY_DETAIL_DATE)
        DetailActions(operationId = detail.id, onEvent = onEvent)
    }
}

/** Botões do detalhe; quebram linha quando não cabem (fonte grande, tela estreita). */
@Composable
private fun DetailActions(operationId: String, onEvent: (HistoryUiEvent) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DetailAction(R.drawable.ic_link, R.string.history_continue_from_result, SemanticsTags.HISTORY_DETAIL_CONTINUE) {
            onEvent(NavigationEvent.ContinueClicked(operationId, ContinueMode.FROM_RESULT))
        }
        DetailAction(R.drawable.ic_edit, R.string.history_edit_expression, SemanticsTags.HISTORY_DETAIL_EDIT) {
            onEvent(NavigationEvent.ContinueClicked(operationId, ContinueMode.EDIT_EXPRESSION))
        }
        DetailAction(R.drawable.ic_lineage, R.string.history_view_lineage, SemanticsTags.HISTORY_DETAIL_LINEAGE) {
            onEvent(NavigationEvent.ViewLineageClicked(operationId))
        }
        DetailAction(R.drawable.ic_copy, R.string.history_copy_result, SemanticsTags.HISTORY_DETAIL_COPY) {
            onEvent(HistoryUiEvent.CopyResultClicked(operationId))
        }
        DetailAction(R.drawable.ic_delete, R.string.history_delete, SemanticsTags.HISTORY_DETAIL_DELETE) {
            onEvent(DeleteEvent.DeleteRequested(operationId))
        }
    }
}

/** Rótulo e valor lidos juntos pelo TalkBack; a tag fica no valor. */
@Composable
private fun DetailField(labelRes: Int, value: String, tag: String) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(text = stringResource(labelRes), style = MaterialTheme.typography.labelMedium)
        Text(text = value, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag(tag))
    }
}

@Composable
private fun DetailAction(iconRes: Int, labelRes: Int, tag: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp).testTag(tag)) {
        Icon(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(text = stringResource(labelRes), modifier = Modifier.padding(start = 8.dp))
    }
}

private object DetailPreviewData {
    val DETAIL = OperationDetailUi(
        id = "1",
        expression = "1÷3",
        result = BigDecimal("0.3333333333333333333333333333333333"),
        postfixNotation = "1 3 ÷",
        angleMode = AngleMode.DEG,
        dateTime = LocalDateTime.of(2026, 12, 3, 21, 15, 7),
    )
}

@PreviewLightDark
@Composable
private fun OperationDetailContentPreview() {
    PersistentCalculatorTheme { OperationDetailContent(DetailPreviewData.DETAIL, onEvent = {}) }
}

@Preview(showBackground = true, locale = "pt-rBR")
@Composable
private fun OperationDetailContentPortuguesePreview() {
    PersistentCalculatorTheme { OperationDetailContent(DetailPreviewData.DETAIL, onEvent = {}) }
}
