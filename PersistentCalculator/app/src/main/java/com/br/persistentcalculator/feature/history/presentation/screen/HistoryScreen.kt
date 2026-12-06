package com.br.persistentcalculator.feature.history.presentation.screen

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.ui.CollectEffects
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.history.presentation.component.ClearHistoryDialog
import com.br.persistentcalculator.feature.history.presentation.component.EmptyHistory
import com.br.persistentcalculator.feature.history.presentation.component.HistoryFormats
import com.br.persistentcalculator.feature.history.presentation.component.OperationDetailSheet
import com.br.persistentcalculator.feature.history.presentation.component.OperationItem
import com.br.persistentcalculator.feature.history.presentation.component.rememberHistoryFormats
import com.br.persistentcalculator.feature.history.presentation.effect.HistoryUiEffect
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.DeleteEvent
import com.br.persistentcalculator.feature.history.presentation.state.DayLabel
import com.br.persistentcalculator.feature.history.presentation.state.HistorySectionUi
import com.br.persistentcalculator.feature.history.presentation.state.HistoryUiState
import com.br.persistentcalculator.feature.history.presentation.state.OperationDetailUi
import com.br.persistentcalculator.feature.history.presentation.state.OperationItemUi
import com.br.persistentcalculator.feature.history.presentation.viewmodel.HistoryViewModel
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * Tela de histórico (spec 07): liga o [HistoryViewModel] à [HistoryContent] e trata os efeitos.
 * - Excluir: Snackbar com Desfazer; o resultado volta ao ViewModel. Um Snackbar novo fecha o anterior, que conta como
 *   "sumiu sem desfazer" e confirma aquela exclusão.
 * - Copiar: área de transferência; no Android 13+ o sistema já confirma, então o Snackbar só aparece abaixo da API 33 (R2.2).
 */
@Composable
fun HistoryScreen(
    onNavigateBack: () -> Unit,
    onContinue: (operationId: String, mode: ContinueMode) -> Unit,
    onOpenLineage: (operationId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    CollectEffects(viewModel.uiEffect) { effect ->
        when (effect) {
            is HistoryUiEffect.ShowUndoDelete -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = resources.getString(R.string.history_deleted),
                    actionLabel = resources.getString(R.string.undo),
                    duration = SnackbarDuration.Short,
                )
                viewModel.onEvent(
                    when (result) {
                        SnackbarResult.ActionPerformed -> DeleteEvent.UndoDeleteClicked(effect.operationId)
                        SnackbarResult.Dismissed -> DeleteEvent.DeleteSnackbarDismissed(effect.operationId)
                    },
                )
            }

            is HistoryUiEffect.CopyToClipboard -> scope.launch {
                clipboard.setClipEntry(
                    ClipData.newPlainText(resources.getString(R.string.history_detail_result), effect.plainResult).toClipEntry(),
                )
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    snackbarHostState.showSnackbar(resources.getString(R.string.history_result_copied))
                }
            }

            is HistoryUiEffect.ShowMessage -> scope.launch { snackbarHostState.showSnackbar(resources.getString(effect.messageRes)) }

            HistoryUiEffect.NavigateBack -> onNavigateBack()

            is HistoryUiEffect.NavigateToCalculator -> onContinue(effect.operationId, effect.mode)

            is HistoryUiEffect.NavigateToLineage -> onOpenLineage(effect.operationId)
        }
    }
    Box(modifier = modifier) {
        HistoryContent(uiState = uiState, onEvent = viewModel::onEvent)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).testTag(SemanticsTags.HISTORY_SNACKBAR),
        )
    }
}

/** Conteúdo stateless do histórico. Só o "diálogo aberto" é estado local (sobrevive à rotação com `rememberSaveable`). */
@Composable
fun HistoryContent(uiState: HistoryUiState, onEvent: (HistoryUiEvent) -> Unit, modifier: Modifier = Modifier) {
    var isClearDialogVisible by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize().background(CalculatorTheme.colors.background).testTag(SemanticsTags.HISTORY_SCREEN)) {
        HistoryTopBar(
            onBackClick = { onEvent(HistoryUiEvent.BackPressed) },
            onClearClick = { isClearDialogVisible = true },
            isClearAvailable = uiState is HistoryUiState.Content,
        )
        when (uiState) {
            HistoryUiState.Loading -> Unit
            HistoryUiState.Empty -> EmptyHistory()
            is HistoryUiState.Content -> HistoryList(sections = uiState.sections, onEvent = onEvent)
        }
    }
    val detail = (uiState as? HistoryUiState.Content)?.selectedDetail
    if (detail != null) {
        OperationDetailSheet(detail = detail, onEvent = onEvent)
    }
    if (isClearDialogVisible) {
        ClearHistoryDialog(
            onConfirm = {
                isClearDialogVisible = false
                onEvent(DeleteEvent.ClearAllConfirmed)
            },
            onDismiss = { isClearDialogVisible = false },
        )
    }
}

@Composable
private fun HistoryTopBar(onBackClick: () -> Unit, onClearClick: () -> Unit, isClearAvailable: Boolean) {
    var isMenuOpen by remember { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(TopBarLayout.BUTTON_SIZE).testTag(SemanticsTags.HISTORY_BACK)) {
            Icon(
                painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.navigate_back),
                tint = CalculatorTheme.colors.accentSecondary,
            )
        }
        Text(
            text = stringResource(R.string.history),
            style = MaterialTheme.typography.titleLarge,
            color = CalculatorTheme.colors.content,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (isClearAvailable) {
            Box {
                IconButton(onClick = {
                    isMenuOpen = true
                }, modifier = Modifier.size(TopBarLayout.BUTTON_SIZE).testTag(SemanticsTags.HISTORY_MENU)) {
                    Icon(
                        painterResource(R.drawable.ic_more_vert),
                        stringResource(R.string.history_more_options),
                        tint = CalculatorTheme.colors.accentSecondary,
                    )
                }
                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.history_clear)) },
                        onClick = {
                            isMenuOpen = false
                            onClearClick()
                        },
                        modifier = Modifier.testTag(SemanticsTags.HISTORY_CLEAR),
                    )
                }
            }
        }
    }
}

/** R5.1: `key` estável por operação e `contentType` separando cabeçalhos de linhas. */
@Composable
private fun HistoryList(sections: List<HistorySectionUi>, onEvent: (HistoryUiEvent) -> Unit) {
    val formats = rememberHistoryFormats()
    LazyColumn(modifier = Modifier.fillMaxSize().testTag(SemanticsTags.HISTORY_LIST)) {
        sections.forEach { section ->
            item(key = section.day.key(), contentType = ContentType.HEADER) { SectionHeader(section.day, formats) }
            items(section.items, key = { it.id }, contentType = { ContentType.ITEM }) { item ->
                OperationItem(
                    item = item,
                    formats = formats,
                    onClick = { onEvent(HistoryUiEvent.ItemClicked(item.id)) },
                    onDelete = { onEvent(DeleteEvent.DeleteRequested(item.id)) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(day: DayLabel, formats: HistoryFormats) {
    val text = when (day) {
        DayLabel.Today -> stringResource(R.string.history_today)
        DayLabel.Yesterday -> stringResource(R.string.history_yesterday)
        is DayLabel.Date -> formats.day.format(day.date)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = CalculatorTheme.colors.accentSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { heading() }
            .testTag(SemanticsTags.HISTORY_SECTION_HEADER),
    )
}

/** Chave do cabeçalho: não colide com os ids (UUID) das operações. */
private fun DayLabel.key(): String = when (this) {
    DayLabel.Today -> "day-today"
    DayLabel.Yesterday -> "day-yesterday"
    is DayLabel.Date -> "day-$date"
}

/** O `IconButton` do Material 3 mede 40 dp; o alvo de toque do app é 48 dp. */
private object TopBarLayout {
    val BUTTON_SIZE = 48.dp
}

private object ContentType {
    const val HEADER = "header"
    const val ITEM = "operation"
}

private object HistoryPreviewData {
    val SECTIONS = listOf(
        HistorySectionUi(
            DayLabel.Today,
            listOf(
                OperationItemUi("2", "3.5×1000000", BigDecimal("3500000"), LocalTime.of(9, 42), isContinuation = true),
                OperationItemUi("1", "1.5+2", BigDecimal("3.5"), LocalTime.of(9, 41), isContinuation = false),
            ),
        ),
        HistorySectionUi(
            DayLabel.Date(LocalDate.of(2026, 12, 1)),
            listOf(OperationItemUi("0", "1÷3", BigDecimal("0.3333333333333333333333333333333333"), LocalTime.of(18, 5), false)),
        ),
    )
    val DETAIL = OperationDetailUi(
        id = "0",
        expression = "1÷3",
        result = BigDecimal("0.3333333333333333333333333333333333"),
        postfixNotation = "1 3 ÷",
        angleMode = AngleMode.DEG,
        dateTime = LocalDateTime.of(2026, 12, 1, 18, 5, 12),
    )
}

@PreviewLightDark
@Composable
private fun HistoryContentPreview() {
    PersistentCalculatorTheme { HistoryContent(uiState = HistoryUiState.Content(HistoryPreviewData.SECTIONS), onEvent = {}) }
}

@Preview(showSystemUi = true, locale = "pt-rBR")
@Composable
private fun HistoryContentPortuguesePreview() {
    PersistentCalculatorTheme { HistoryContent(uiState = HistoryUiState.Content(HistoryPreviewData.SECTIONS), onEvent = {}) }
}

@PreviewLightDark
@Composable
private fun HistoryContentEmptyPreview() {
    PersistentCalculatorTheme { HistoryContent(uiState = HistoryUiState.Empty, onEvent = {}) }
}

@PreviewLightDark
@Composable
private fun HistoryContentDetailOpenPreview() {
    PersistentCalculatorTheme {
        HistoryContent(uiState = HistoryUiState.Content(HistoryPreviewData.SECTIONS, HistoryPreviewData.DETAIL), onEvent = {})
    }
}
