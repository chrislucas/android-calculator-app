package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.ButtonBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBeige
import com.br.persistentcalculator.core.designsystem.theme.CalculatorPurple
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.domain.editor.ScientificKeyId
import com.br.persistentcalculator.feature.calculator.domain.editor.ScientificKeyLayout
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.ScientificEvent
import com.br.persistentcalculator.feature.calculator.presentation.mapper.ScientificKeyLabels

private val ScientificFont = 18.sp

/** Grade 4 × 4 do painel (R1.1). As duas primeiras células são controles: `2nd` e `DEG/RAD`. */
private val KeyGrid: List<List<ScientificKeyId?>> = listOf(
    listOf(null, null, ScientificKeyId.SQRT, ScientificKeyId.ABS),
    listOf(ScientificKeyId.SIN, ScientificKeyId.COS, ScientificKeyId.TAN, ScientificKeyId.PI),
    listOf(ScientificKeyId.LN, ScientificKeyId.LOG, ScientificKeyId.RECIPROCAL, ScientificKeyId.E),
    listOf(ScientificKeyId.EXP, ScientificKeyId.SQUARE, ScientificKeyId.POWER, ScientificKeyId.FACTORIAL),
)

/** `testTag` da tecla do painel: `KEY_SCIENTIFIC_PREFIX` + id em minúsculas. */
fun scientificKeyTag(id: ScientificKeyId): String = SemanticsTags.KEY_SCIENTIFIC_PREFIX + id.name.lowercase()

/**
 * Painel científico. Rótulo e descrição falada de cada tecla vêm da tecla resolvida com o `2nd` atual (R1.2); o toque manda
 * só o id e o ViewModel resolve de novo, então a UI não decide o que é inserido.
 */
@Composable
fun ScientificKeyboard(
    angleMode: AngleMode,
    isSecondFunctionActive: Boolean,
    onEvent: (CalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    buttonSpacing: Dp = 8.dp,
) {
    Column(modifier = modifier.testTag(SemanticsTags.SCIENTIFIC_PANEL), verticalArrangement = Arrangement.spacedBy(buttonSpacing)) {
        KeyGrid.forEachIndexed { rowIndex, row ->
            KeyRow(buttonSpacing) {
                if (rowIndex == 0) {
                    SecondKey(isSecondFunctionActive, onEvent)
                    AngleModeKey(angleMode, onEvent)
                }
                row.filterNotNull().forEach { id -> ScientificKey(id, isSecondFunctionActive, onEvent) }
            }
        }
    }
}

@Composable
private fun RowScope.SecondKey(isActive: Boolean, onEvent: (CalculatorUiEvent) -> Unit) {
    KeyboardKey(
        text = stringResource(R.string.second),
        testTag = SemanticsTags.KEY_SECOND,
        onClick = { onEvent(ScientificEvent.SecondFunctionToggled) },
        contentDescription = stringResource(R.string.cd_second),
        textColor = if (isActive) CalculatorBackground else CalculatorPurple,
        fontSize = ScientificFont,
        background = if (isActive) CalculatorPurple else ButtonBackground,
        isSelected = isActive,
    )
}

@Composable
private fun RowScope.AngleModeKey(angleMode: AngleMode, onEvent: (CalculatorUiEvent) -> Unit) {
    val label = ScientificKeyLabels.labelFor(angleMode)
    KeyboardKey(
        text = stringResource(label.label),
        testTag = SemanticsTags.KEY_ANGLE_MODE,
        onClick = { onEvent(ScientificEvent.AngleModeToggled) },
        contentDescription = stringResource(R.string.cd_angle_mode, stringResource(label.description)),
        textColor = CalculatorPurple,
        fontSize = ScientificFont,
    )
}

@Composable
private fun RowScope.ScientificKey(id: ScientificKeyId, isSecondFunctionActive: Boolean, onEvent: (CalculatorUiEvent) -> Unit) {
    val label = ScientificKeyLabels.labelFor(ScientificKeyLayout.resolve(id, isSecondFunctionActive))
    // Tecla que muda com o 2nd fica destacada enquanto ele está ligado.
    val isSwapped = isSecondFunctionActive && ScientificKeyLayout.hasInverse(id)
    KeyboardKey(
        text = stringResource(label.label),
        testTag = scientificKeyTag(id),
        onClick = { onEvent(ScientificEvent.KeyPressed(id)) },
        contentDescription = stringResource(label.description),
        textColor = if (isSwapped) CalculatorPurple else CalculatorBeige,
        fontSize = ScientificFont,
    )
}

@Composable
private fun ScientificKeyboardPreviewFrame(angleMode: AngleMode, isSecondFunctionActive: Boolean) {
    PersistentCalculatorTheme {
        ScientificKeyboard(
            angleMode = angleMode,
            isSecondFunctionActive = isSecondFunctionActive,
            onEvent = {},
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp)
                .width(360.dp)
                .height(240.dp),
        )
    }
}

@Preview
@Composable
private fun ScientificKeyboardPreview() {
    ScientificKeyboardPreviewFrame(angleMode = AngleMode.DEG, isSecondFunctionActive = false)
}

@Preview
@Composable
private fun ScientificKeyboardSecondActivePreview() {
    ScientificKeyboardPreviewFrame(angleMode = AngleMode.DEG, isSecondFunctionActive = true)
}

@Preview(locale = "pt-rBR")
@Composable
private fun ScientificKeyboardRadiansPortuguesePreview() {
    ScientificKeyboardPreviewFrame(angleMode = AngleMode.RAD, isSecondFunctionActive = false)
}
