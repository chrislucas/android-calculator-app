package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.core.designsystem.component.CalculatorButton
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme

// Sem preview: blocos de layout dos teclados; as previews ficam em BasicCalculatorKeyboard e ScientificKeyboard.

/** Linha de teclado: divide a altura da coluna com as outras linhas. */
@Composable
internal fun ColumnScope.KeyRow(spacing: Dp, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** Tecla que ocupa a célula inteira. [isSelected] (ex.: `2nd` ligado) vai para a semântica, não só para a cor. */
@Composable
internal fun RowScope.KeyboardKey(
    text: String,
    testTag: String,
    onClick: () -> Unit,
    contentDescription: String? = null,
    textColor: Color = CalculatorTheme.colors.content,
    fontSize: TextUnit = 28.sp,
    background: Color = CalculatorTheme.colors.keySurface,
    isSelected: Boolean? = null,
) {
    CalculatorButton(
        text = text,
        onClick = onClick,
        contentDescription = contentDescription,
        style = TextStyle(background = background, color = textColor, fontSize = fontSize, fontWeight = FontWeight.Medium),
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .semantics { isSelected?.let { selected = it } }
            .testTag(testTag),
    )
}
