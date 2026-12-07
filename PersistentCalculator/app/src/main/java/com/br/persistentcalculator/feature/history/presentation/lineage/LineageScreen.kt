package com.br.persistentcalculator.feature.history.presentation.lineage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.ui.CollectEffects
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.history.presentation.component.HistoryFormats
import com.br.persistentcalculator.feature.history.presentation.component.rememberHistoryFormats
import java.math.BigDecimal
import org.koin.compose.viewmodel.koinViewModel

/** O `IconButton` do Material 3 mede 40 dp; o alvo de toque do app é 48 dp. */
private object LineageLayout {
    val BUTTON_SIZE = 48.dp
}

private object LineageContentType {
    const val NODE = "node"
    const val CURRENT = "current"
    const val HEADER = "header"
}

/** Tela da cadeia (spec 08, R2). Quem decide o que cada navegação faz com a pilha é o `AppNavHost`. */
@Composable
fun LineageScreen(
    onNavigateBack: () -> Unit,
    onOpenLineage: (operationId: String) -> Unit,
    onSwitchBranch: (operationId: String) -> Unit,
    onContinue: (operationId: String, mode: ContinueMode) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LineageViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CollectEffects(viewModel.uiEffect) { effect ->
        when (effect) {
            is LineageUiEffect.NavigateToLineage -> onOpenLineage(effect.operationId)
            is LineageUiEffect.SwitchBranch -> onSwitchBranch(effect.operationId)
            is LineageUiEffect.NavigateToCalculator -> onContinue(effect.operationId, effect.mode)
            LineageUiEffect.NavigateBack -> onNavigateBack()
        }
    }
    LineageContent(uiState = uiState, onEvent = viewModel::onEvent, modifier = modifier)
}

/**
 * Conteúdo stateless: linha do tempo da raiz até a atual (em destaque, com o seletor de ramos e as ações de continuar),
 * depois as filhas. `NotFound` mostra o aviso e o voltar.
 */
@Composable
fun LineageContent(uiState: LineageUiState, onEvent: (LineageUiEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().background(CalculatorTheme.colors.background).testTag(SemanticsTags.LINEAGE_SCREEN)) {
        LineageTopBar(onBackClick = { onEvent(LineageUiEvent.BackClicked) })
        when (uiState) {
            LineageUiState.Loading -> Unit
            LineageUiState.NotFound -> NotFound()
            is LineageUiState.Content -> LineageList(lineage = uiState.lineage, onEvent = onEvent)
        }
    }
}

@Composable
private fun LineageTopBar(onBackClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(LineageLayout.BUTTON_SIZE).testTag(SemanticsTags.LINEAGE_BACK)) {
            Icon(
                painterResource(R.drawable.ic_arrow_back),
                stringResource(R.string.navigate_back),
                tint = CalculatorTheme.colors.accentSecondary,
            )
        }
        Text(
            text = stringResource(R.string.lineage_title),
            style = MaterialTheme.typography.titleLarge,
            color = CalculatorTheme.colors.content,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
    }
}

@Composable
private fun LineageList(lineage: OperationLineageUi, onEvent: (LineageUiEvent) -> Unit) {
    val formats = rememberHistoryFormats()
    val chainSize = lineage.ancestors.size + 1
    LazyColumn(modifier = Modifier.fillMaxSize().testTag(SemanticsTags.LINEAGE_LIST)) {
        itemsIndexed(lineage.ancestors, key = { _, node -> node.id }, contentType = { _, _ -> LineageContentType.NODE }) { index, node ->
            LineageTimelineNode(
                node = node,
                position = timelinePosition(index, chainSize),
                isCurrent = false,
                formats = formats,
                tag = SemanticsTags.LINEAGE_NODE_PREFIX + node.id,
                onClick = { onEvent(LineageUiEvent.OperationClicked(node.id)) },
            )
        }
        item(key = "current-${lineage.current.id}", contentType = LineageContentType.CURRENT) {
            CurrentOperation(lineage = lineage, position = timelinePosition(chainSize - 1, chainSize), formats = formats, onEvent = onEvent)
        }
        item(key = "children-header", contentType = LineageContentType.HEADER) { ChildrenHeader(isEmpty = lineage.children.isEmpty()) }
        itemsIndexed(lineage.children, key = { _, node -> node.id }, contentType = { _, _ -> LineageContentType.NODE }) { index, node ->
            LineageTimelineNode(
                node = node,
                position = timelinePosition(index, lineage.children.size),
                isCurrent = false,
                formats = formats,
                tag = SemanticsTags.LINEAGE_NODE_PREFIX + node.id,
                onClick = { onEvent(LineageUiEvent.OperationClicked(node.id)) },
            )
        }
    }
}

@Composable
private fun CurrentOperation(
    lineage: OperationLineageUi,
    position: TimelinePosition,
    formats: HistoryFormats,
    onEvent: (LineageUiEvent) -> Unit,
) {
    Column {
        LineageTimelineNode(
            node = lineage.current,
            position = position,
            isCurrent = true,
            formats = formats,
            tag = SemanticsTags.LINEAGE_CURRENT,
        )
        lineage.branch?.let { branch ->
            BranchSwitcher(
                branch = branch,
                onPrevious = { onEvent(LineageUiEvent.PreviousBranchClicked) },
                onNext = { onEvent(LineageUiEvent.NextBranchClicked) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ContinueAction(R.drawable.ic_link, R.string.history_continue_from_result, SemanticsTags.LINEAGE_CONTINUE) {
                onEvent(LineageUiEvent.ContinueClicked(ContinueMode.FROM_RESULT))
            }
            ContinueAction(R.drawable.ic_edit, R.string.history_edit_expression, SemanticsTags.LINEAGE_EDIT) {
                onEvent(LineageUiEvent.ContinueClicked(ContinueMode.EDIT_EXPRESSION))
            }
        }
    }
}

@Composable
private fun ContinueAction(iconRes: Int, labelRes: Int, tag: String, onClick: () -> Unit) {
    // Bege do app: o conteúdo padrão do OutlinedButton fica com pouco contraste sobre o fundo preto (visto no AVD).
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CalculatorTheme.colors.accentSecondary),
        modifier = Modifier.heightIn(min = LineageLayout.BUTTON_SIZE).testTag(tag),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(text = stringResource(labelRes), modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun ChildrenHeader(isEmpty: Boolean) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = stringResource(R.string.lineage_children),
            style = MaterialTheme.typography.titleSmall,
            color = CalculatorTheme.colors.accentSecondary,
            modifier = Modifier.semantics { heading() }.testTag(SemanticsTags.LINEAGE_CHILDREN_HEADER),
        )
        if (isEmpty) {
            Text(
                text = stringResource(R.string.lineage_no_children),
                color = CalculatorTheme.colors.contentMuted,
                modifier = Modifier.padding(top = 8.dp).testTag(SemanticsTags.LINEAGE_NO_CHILDREN),
            )
        }
    }
}

@Composable
private fun NotFound() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.lineage_not_found),
            style = MaterialTheme.typography.titleMedium,
            color = CalculatorTheme.colors.content,
            modifier = Modifier.testTag(SemanticsTags.LINEAGE_NOT_FOUND),
        )
    }
}

private object LineagePreviewData {
    private val ROOT = LineageNodeUi("1", "2+3", BigDecimal(5))
    private val MIDDLE = LineageNodeUi("2", "5×4", BigDecimal(20))
    private val CHILD = LineageNodeUi("3", "20−1", BigDecimal(19))
    val ROOT_ONLY = OperationLineageUi(emptyList(), ROOT, listOf(MIDDLE), branch = null)
    val WITH_BRANCHES = OperationLineageUi(listOf(ROOT), MIDDLE, listOf(CHILD), BranchUi(2, 3, previousId = "a", nextId = "c"))
}

@PreviewLightDark
@Composable
private fun LineageRootPreview() {
    PersistentCalculatorTheme { LineageContent(LineageUiState.Content(LineagePreviewData.ROOT_ONLY), onEvent = {}) }
}

@Preview(showSystemUi = true, locale = "pt-rBR")
@Composable
private fun LineageWithBranchesPreview() {
    PersistentCalculatorTheme { LineageContent(LineageUiState.Content(LineagePreviewData.WITH_BRANCHES), onEvent = {}) }
}

@PreviewLightDark
@Composable
private fun LineageNotFoundPreview() {
    PersistentCalculatorTheme { LineageContent(LineageUiState.NotFound, onEvent = {}) }
}
