package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.core.ui.format.rememberExpressionFormatter
import com.br.persistentcalculator.feature.calculator.presentation.state.TapeEntryUi
import java.math.BigDecimal

/** Altura máxima da lista da fita: até ~2,5 linhas visíveis, o visor continua sendo o principal. */
internal val SessionTapeMaxHeight = 120.dp

private object TapeLayout {
    val MAX_HEIGHT = SessionTapeMaxHeight
    val ROW_MIN_HEIGHT = 48.dp
    const val TEXT_SIZE_SP = 18
}

/**
 * Fita da sessão acima do visor (spec 06, R2): `expressão = resultado`, a mais recente embaixo, rolando sozinha para a
 * última quando chega uma nova. Tocar numa linha envia a chave dela em [onEntryClick] (o ViewModel insere o resultado).
 *
 * Com [isCollapsible] (tela baixa com o painel científico aberto, R2.3), começa recolhida: só um controle com o número de
 * contas, que expande e recolhe. Sem contas, não ocupa espaço.
 */
@Composable
fun SessionTape(entries: List<TapeEntryUi>, onEntryClick: (Long) -> Unit, isCollapsible: Boolean, modifier: Modifier = Modifier) {
    if (entries.isEmpty()) return
    var isExpanded by rememberSaveable(isCollapsible) { mutableStateOf(!isCollapsible) }
    Column(modifier = modifier.fillMaxWidth().testTag(SemanticsTags.SESSION_TAPE)) {
        if (isCollapsible) {
            TapeToggle(count = entries.size, isExpanded = isExpanded, onClick = { isExpanded = !isExpanded })
        }
        if (isExpanded) TapeList(entries = entries, onEntryClick = onEntryClick)
    }
}

@Composable
private fun TapeToggle(count: Int, isExpanded: Boolean, onClick: () -> Unit) {
    val action = stringResource(if (isExpanded) R.string.session_tape_hide else R.string.session_tape_show)
    val countText = pluralStringResource(R.plurals.session_tape_count, count, count)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TapeLayout.ROW_MIN_HEIGHT)
            .clickable(role = Role.Button, onClickLabel = action, onClick = onClick)
            .semantics {
                contentDescription = action
                stateDescription = countText
            }
            .testTag(SemanticsTags.SESSION_TAPE_TOGGLE),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                if (isExpanded) R.string.session_tape_toggle_expanded else R.string.session_tape_toggle_collapsed,
                countText,
            ),
            color = CalculatorTheme.colors.accentSecondary,
        )
    }
}

@Composable
private fun TapeList(entries: List<TapeEntryUi>, onEntryClick: (Long) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { NumberFormatter(locale) }
    val expressionFormatter = rememberExpressionFormatter()
    val listState = rememberLazyListState()
    // R2.1: a conta nova aparece embaixo e a lista desce até ela.
    LaunchedEffect(entries.size) { listState.animateScrollToItem(entries.lastIndex) }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().heightIn(max = TapeLayout.MAX_HEIGHT).testTag(SemanticsTags.SESSION_TAPE_LIST),
    ) {
        items(entries, key = { it.timestamp }) { entry ->
            val text = stringResource(
                R.string.session_tape_entry,
                expressionFormatter.format(entry.expression),
                formatter.formatResult(entry.result),
            )
            Text(
                text = text,
                color = CalculatorTheme.colors.contentMuted,
                fontSize = TapeLayout.TEXT_SIZE_SP.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TapeLayout.ROW_MIN_HEIGHT)
                    .clickable(role = Role.Button) { onEntryClick(entry.timestamp) }
                    .padding(vertical = 12.dp)
                    .testTag(SemanticsTags.SESSION_TAPE_ENTRY_PREFIX + entry.timestamp),
            )
        }
    }
}

private object PreviewData {
    val ENTRIES = listOf(
        TapeEntryUi(1L, "2+3", BigDecimal(5)),
        TapeEntryUi(2L, "5×4", BigDecimal(20)),
        TapeEntryUi(3L, "1÷3", BigDecimal("0.3333333333333333333333333333333333")),
    )
}

@PreviewLightDark
@Composable
private fun SessionTapePreview() {
    PersistentCalculatorTheme {
        SessionTape(PreviewData.ENTRIES, onEntryClick = {
        }, isCollapsible = false, modifier = Modifier.background(CalculatorTheme.colors.background))
    }
}

@Preview(locale = "pt-rBR")
@Composable
private fun SessionTapeCollapsedPortuguesePreview() {
    PersistentCalculatorTheme {
        SessionTape(PreviewData.ENTRIES, onEntryClick = {
        }, isCollapsible = true, modifier = Modifier.background(CalculatorTheme.colors.background))
    }
}
