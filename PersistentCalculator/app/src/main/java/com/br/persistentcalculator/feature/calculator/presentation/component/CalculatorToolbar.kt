package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.component.CalculatorIconButton
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBeige
import com.br.persistentcalculator.core.designsystem.theme.CalculatorPurple
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags

/**
 * Barra acima do teclado: histórico, gráficos e painel científico à esquerda; desfazer, refazer e apagar à direita.
 * Sem [onScientificClick] (painel sempre visível na tela larga), o botão do painel some. Desfazer e refazer ficam
 * desabilitados (e apagados) sem [canUndo]/[canRedo] (spec 06, R3.4).
 */
@Composable
fun CalculatorToolbar(
    onHistoryClick: () -> Unit,
    onGraphClick: () -> Unit,
    onScientificClick: (() -> Unit)?,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier,
    isScientificPanelVisible: Boolean = false,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolbarButton(R.drawable.ic_history, stringResource(R.string.history), SemanticsTags.TOOLBAR_HISTORY, onHistoryClick)
            ToolbarButton(R.drawable.ic_graph, stringResource(R.string.graph), SemanticsTags.TOOLBAR_GRAPH, onGraphClick)
            if (onScientificClick != null) {
                ToolbarButton(
                    R.drawable.ic_scientific,
                    stringResource(R.string.scientific),
                    SemanticsTags.TOOLBAR_SCIENTIFIC,
                    onScientificClick,
                    isSelected = isScientificPanelVisible,
                )
            }
        }
        Row {
            ToolbarButton(R.drawable.ic_undo, stringResource(R.string.undo), SemanticsTags.TOOLBAR_UNDO, onUndoClick, enabled = canUndo)
            ToolbarButton(R.drawable.ic_redo, stringResource(R.string.redo), SemanticsTags.TOOLBAR_REDO, onRedoClick, enabled = canRedo)
            ToolbarButton(R.drawable.ic_backspace, stringResource(R.string.backspace), SemanticsTags.KEY_BACKSPACE, onBackspaceClick)
        }
    }
}

@Composable
private fun ToolbarButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    isSelected: Boolean? = null,
    enabled: Boolean = true,
) {
    CalculatorIconButton(
        onClick = onClick,
        backgroundColor = Color.Transparent,
        contentDescription = contentDescription,
        enabled = enabled,
        // Alvo de toque de 48 dp mesmo com o ícone de 20 dp.
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { isSelected?.let { selected = it } }
            .testTag(testTag),
        icon = {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = when {
                    !enabled -> Color.DarkGray
                    isSelected == true -> CalculatorPurple
                    else -> CalculatorBeige
                },
                modifier = Modifier.size(20.dp),
            )
        },
    )
}

@Preview
@Composable
private fun CalculatorToolbarPanelOpenPreview() {
    PersistentCalculatorTheme {
        CalculatorToolbar(
            onHistoryClick = {},
            onGraphClick = {},
            onScientificClick = {},
            onUndoClick = {},
            onRedoClick = {},
            onBackspaceClick = {},
            isScientificPanelVisible = true,
            canUndo = true,
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp),
        )
    }
}

@Preview
@Composable
private fun CalculatorToolbarPreview() {
    PersistentCalculatorTheme {
        CalculatorToolbar(
            onHistoryClick = {},
            onGraphClick = {},
            onScientificClick = {},
            onUndoClick = {},
            onRedoClick = {},
            onBackspaceClick = {},
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp),
        )
    }
}
