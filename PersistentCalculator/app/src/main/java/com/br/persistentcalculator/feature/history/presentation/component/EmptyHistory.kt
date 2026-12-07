package com.br.persistentcalculator.feature.history.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags

/** Estado vazio (R1.4): ícone decorativo e texto que explica de onde vêm as contas. */
@Composable
internal fun EmptyHistory(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp).testTag(SemanticsTags.HISTORY_EMPTY),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_history),
            contentDescription = null,
            tint = CalculatorTheme.colors.accentSecondary,
            modifier = Modifier.size(72.dp),
        )
        Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = CalculatorTheme.colors.content,
            textAlign = TextAlign.Center,
        )
        Text(text = stringResource(R.string.history_empty_text), color = CalculatorTheme.colors.contentMuted, textAlign = TextAlign.Center)
    }
}

@PreviewLightDark
@Composable
private fun EmptyHistoryPreview() {
    PersistentCalculatorTheme { EmptyHistory(modifier = Modifier.background(CalculatorTheme.colors.background)) }
}
