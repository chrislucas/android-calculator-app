package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent

/** Confirmação de **Limpar gráficos** (spec 12, R3.4): avisa que as funções gravadas também somem e que não há desfazer. */
@Composable
internal fun ClearGraphsDialog(onEvent: (GraphUiEvent) -> Unit, modifier: Modifier = Modifier) {
    AlertDialog(
        onDismissRequest = { onEvent(FunctionEvent.ClearAllDismissed) },
        title = { Text(stringResource(R.string.graph_clear_dialog_title)) },
        text = { Text(stringResource(R.string.graph_clear_dialog_text)) },
        confirmButton = {
            TextButton(onClick = {
                onEvent(FunctionEvent.ClearAllConfirmed)
            }, modifier = Modifier.testTag(SemanticsTags.GRAPH_CLEAR_CONFIRM)) {
                Text(stringResource(R.string.graph_clear_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onEvent(FunctionEvent.ClearAllDismissed)
            }, modifier = Modifier.testTag(SemanticsTags.GRAPH_CLEAR_CANCEL)) {
                Text(stringResource(R.string.cancel))
            }
        },
        modifier = modifier.testTag(SemanticsTags.GRAPH_CLEAR_DIALOG),
    )
}

@PreviewLightDark
@Composable
private fun ClearGraphsDialogPreview() {
    PersistentCalculatorTheme { ClearGraphsDialog(onEvent = {}) }
}
