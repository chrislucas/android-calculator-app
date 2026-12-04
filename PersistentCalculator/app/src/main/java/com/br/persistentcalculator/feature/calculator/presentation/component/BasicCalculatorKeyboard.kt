package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.component.CalculatorButton
import com.br.persistentcalculator.core.designsystem.theme.ButtonBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorPurple
import com.br.persistentcalculator.core.designsystem.theme.CalculatorRed
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent

private val DigitFont = 28.sp
private val OperatorFont = 32.sp
private val SignFont = 24.sp

/** Teclado básico 4 × 5. Cada tecla vira um [CalculatorUiEvent]; as linhas dividem a altura disponível. */
@Composable
fun BasicCalculatorKeyboard(onEvent: (CalculatorUiEvent) -> Unit, modifier: Modifier = Modifier, buttonSpacing: Dp = 16.dp) {
    val locale = LocalConfiguration.current.locales[0]
    val decimalSeparator = remember(locale) { NumberFormatter(locale).decimalSeparator.toString() }
    val operator = { value: BinaryOperator -> InputEvent.OperatorPressed(value) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(buttonSpacing)) {
        KeyRow(buttonSpacing) {
            Key(
                stringResource(R.string.clear),
                SemanticsTags.KEY_CLEAR,
                EditEvent.ClearPressed,
                onEvent,
                stringResource(R.string.cd_clear),
                CalculatorRed,
            )
            Key(
                stringResource(R.string.parentheses),
                SemanticsTags.KEY_PARENTHESIS,
                InputEvent.ParenthesisPressed,
                onEvent,
                stringResource(R.string.cd_parentheses),
                CalculatorPurple,
            )
            Key(
                stringResource(R.string.percent),
                SemanticsTags.KEY_PERCENT,
                InputEvent.PercentPressed,
                onEvent,
                stringResource(R.string.cd_percent),
                CalculatorPurple,
            )
            Key(
                stringResource(R.string.divide),
                SemanticsTags.KEY_DIVIDE,
                operator(BinaryOperator.DIVIDE),
                onEvent,
                stringResource(R.string.cd_divide),
                CalculatorPurple,
                OperatorFont,
            )
        }
        KeyRow(buttonSpacing) {
            DigitKey(7, onEvent)
            DigitKey(8, onEvent)
            DigitKey(9, onEvent)
            Key(
                stringResource(R.string.multiply),
                SemanticsTags.KEY_MULTIPLY,
                operator(BinaryOperator.MULTIPLY),
                onEvent,
                stringResource(R.string.cd_multiply),
                CalculatorPurple,
                OperatorFont,
            )
        }
        KeyRow(buttonSpacing) {
            DigitKey(4, onEvent)
            DigitKey(5, onEvent)
            DigitKey(6, onEvent)
            Key(
                stringResource(R.string.subtract),
                SemanticsTags.KEY_MINUS,
                operator(BinaryOperator.SUBTRACT),
                onEvent,
                stringResource(R.string.cd_subtract),
                CalculatorPurple,
                OperatorFont,
            )
        }
        KeyRow(buttonSpacing) {
            DigitKey(1, onEvent)
            DigitKey(2, onEvent)
            DigitKey(3, onEvent)
            Key(
                stringResource(R.string.add),
                SemanticsTags.KEY_PLUS,
                operator(BinaryOperator.ADD),
                onEvent,
                stringResource(R.string.cd_add),
                CalculatorPurple,
                OperatorFont,
            )
        }
        KeyRow(buttonSpacing) {
            Key(
                stringResource(R.string.plus_minus),
                SemanticsTags.KEY_TOGGLE_SIGN,
                InputEvent.ToggleSignPressed,
                onEvent,
                stringResource(R.string.cd_plus_minus),
                fontSize = SignFont,
            )
            DigitKey(0, onEvent)
            Key(decimalSeparator, SemanticsTags.KEY_DECIMAL, InputEvent.DecimalPointPressed, onEvent, stringResource(R.string.cd_decimal))
            Key(
                stringResource(R.string.equals),
                SemanticsTags.KEY_EQUALS,
                CalculatorUiEvent.EqualsPressed,
                onEvent,
                stringResource(R.string.cd_equals),
                fontSize = OperatorFont,
                background = CalculatorPurple,
            )
        }
    }
}

@Composable
private fun ColumnScope.KeyRow(spacing: Dp, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

@Composable
private fun RowScope.DigitKey(value: Int, onEvent: (CalculatorUiEvent) -> Unit) {
    val labels = listOf(
        R.string.num0, R.string.num1, R.string.num2, R.string.num3, R.string.num4,
        R.string.num5, R.string.num6, R.string.num7, R.string.num8, R.string.num9,
    )
    Key(stringResource(labels[value]), SemanticsTags.KEY_DIGIT_PREFIX + value, InputEvent.DigitPressed(value), onEvent)
}

@Composable
private fun RowScope.Key(
    text: String,
    testTag: String,
    event: CalculatorUiEvent,
    onEvent: (CalculatorUiEvent) -> Unit,
    contentDescription: String? = null,
    textColor: Color = Color.White,
    fontSize: TextUnit = DigitFont,
    background: Color = ButtonBackground,
) {
    CalculatorButton(
        text = text,
        onClick = { onEvent(event) },
        contentDescription = contentDescription,
        style = TextStyle(background = background, color = textColor, fontSize = fontSize, fontWeight = FontWeight.Medium),
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .testTag(testTag),
    )
}

@Preview
@Composable
private fun BasicCalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        BasicCalculatorKeyboard(
            onEvent = {},
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp)
                .height(480.dp),
        )
    }
}

@Preview(locale = "pt-rBR")
@Composable
private fun BasicCalculatorKeyboardPortuguesePreview() {
    PersistentCalculatorTheme {
        BasicCalculatorKeyboard(
            onEvent = {},
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp)
                .height(480.dp),
        )
    }
}
