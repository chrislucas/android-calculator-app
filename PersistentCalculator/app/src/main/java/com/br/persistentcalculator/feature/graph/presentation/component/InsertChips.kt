package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags

/** Linha rolável de atalhos para a função em edição (R1.2); o teclado do sistema continua disponível. */
@Composable
internal fun InsertChips(onInsert: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp)
            .testTag(SemanticsTags.GRAPH_CHIPS),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InsertSnippets.forEach { snippet ->
            val text = stringResource(snippet.textRes)
            val spoken = snippet.spokenRes?.let { stringResource(it) }
            SuggestionChip(
                onClick = { onInsert(text) },
                label = { Text(text) },
                colors = SuggestionChipDefaults.suggestionChipColors(labelColor = CalculatorTheme.colors.content),
                border = SuggestionChipDefaults.suggestionChipBorder(enabled = true, borderColor = CalculatorTheme.colors.outline),
                modifier = Modifier
                    .semantics { if (spoken != null) contentDescription = spoken }
                    .testTag(SemanticsTags.GRAPH_CHIP_PREFIX + snippet.id),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun InsertChipsPreview() {
    PersistentCalculatorTheme { Surface { InsertChips(onInsert = {}) } }
}
