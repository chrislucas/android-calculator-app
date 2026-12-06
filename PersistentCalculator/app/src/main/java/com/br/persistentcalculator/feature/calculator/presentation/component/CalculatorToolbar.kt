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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.component.CalculatorIconButton
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags

/**
 * Barra acima do teclado: histórico, gráficos, tema (spec 13) e painel científico à esquerda; desfazer, refazer e apagar à
 * direita. [onThemeClick] recebe o centro do botão de tema na raiz.
 * Sem [onScientificClick] (painel sempre visível na tela larga), o botão do painel some. Desfazer e refazer ficam
 * desabilitados (e apagados) sem [canUndo]/[canRedo] (spec 06, R3.4).
 */
@Composable
fun CalculatorToolbar(
    onHistoryClick: () -> Unit,
    onGraphClick: () -> Unit,
    onThemeClick: (centerInRoot: Offset) -> Unit,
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
            .bleedHorizontally(ToolbarLayout.BLEED)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Sem espaço extra: cada botão já tem 48 dp com o ícone de 20 dp no meio.
        Row {
            ToolbarButton(R.drawable.ic_history, stringResource(R.string.history), SemanticsTags.TOOLBAR_HISTORY, onHistoryClick)
            ToolbarButton(R.drawable.ic_graph, stringResource(R.string.graph), SemanticsTags.TOOLBAR_GRAPH, onGraphClick)
            ThemeToggleButton(isDarkTheme = CalculatorTheme.colors.isDark, onToggle = onThemeClick)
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

private object ToolbarLayout {
    /**
     * Sete botões de 48 dp somam 336 dp; num aparelho de 360 dp, o padding de 16 dp da tela deixa 328 dp. A barra avança
     * até 8 dp sobre o padding de cada lado (os ícones de 20 dp continuam longe da borda) para nenhum alvo ficar menor.
     */
    val BLEED = 8.dp
}

private fun Modifier.bleedHorizontally(bleed: Dp): Modifier = layout { measurable, constraints ->
    if (!constraints.hasBoundedWidth) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val extra = bleed.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + 2 * extra, maxWidth = constraints.maxWidth + 2 * extra),
    )
    layout(placeable.width - 2 * extra, placeable.height) { placeable.place(-extra, 0) }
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
                    !enabled -> CalculatorTheme.colors.contentDisabled
                    isSelected == true -> CalculatorTheme.colors.accent
                    else -> CalculatorTheme.colors.accentSecondary
                },
                modifier = Modifier.size(20.dp),
            )
        },
    )
}

@PreviewLightDark
@Composable
private fun CalculatorToolbarPanelOpenPreview() {
    PersistentCalculatorTheme {
        CalculatorToolbar(
            onHistoryClick = {},
            onGraphClick = {},
            onThemeClick = {},
            onScientificClick = {},
            onUndoClick = {},
            onRedoClick = {},
            onBackspaceClick = {},
            isScientificPanelVisible = true,
            canUndo = true,
            modifier = Modifier
                .background(CalculatorTheme.colors.background)
                .padding(16.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun CalculatorToolbarPreview() {
    PersistentCalculatorTheme {
        CalculatorToolbar(
            onHistoryClick = {},
            onGraphClick = {},
            onThemeClick = {},
            onScientificClick = {},
            onUndoClick = {},
            onRedoClick = {},
            onBackspaceClick = {},
            modifier = Modifier
                .background(CalculatorTheme.colors.background)
                .padding(16.dp),
        )
    }
}
