package com.br.persistentcalculator.feature.history.presentation.component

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

/** Confirmação de "Limpar histórico" (R3.3): avisa que a fita da sessão também some e que não há desfazer. */
@Composable
internal fun ClearHistoryDialog(onConfirm: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.history_clear_dialog_title)) },
        text = { Text(stringResource(R.string.history_clear_dialog_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(SemanticsTags.HISTORY_CLEAR_CONFIRM)) {
                Text(stringResource(R.string.history_clear_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(SemanticsTags.HISTORY_CLEAR_CANCEL)) {
                Text(stringResource(R.string.cancel))
            }
        },
        modifier = modifier.testTag(SemanticsTags.HISTORY_CLEAR_DIALOG),
    )
}

@PreviewLightDark
@Composable
private fun ClearHistoryDialogPreview() {
    PersistentCalculatorTheme { ClearHistoryDialog(onConfirm = {}, onDismiss = {}) }
}
