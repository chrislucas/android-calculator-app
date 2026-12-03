package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.component.CalculatorButton
import com.br.persistentcalculator.core.designsystem.theme.CalculatorPurple
import com.br.persistentcalculator.core.designsystem.theme.CalculatorRed
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme

@Composable
fun ColumnScope.BasicCalculatorKeyboard(
    onClearClick: () -> Unit,
    onOperatorClick: (String) -> Unit,
    onNumberClick: (String) -> Unit,
    onPercentageClick: () -> Unit,
    onPlusMinusClick: () -> Unit,
    onDecimalClick: () -> Unit,
    onEqualsClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSpacing: Dp = 16.dp,
) {
    val buttonModifier = Modifier
        .aspectRatio(1f)
        .weight(1f)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(buttonSpacing),
    ) {
        // Row 1: C, (), %, /
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.clear),
                contentDescription = stringResource(R.string.cd_clear),
                style = TextStyle(color = CalculatorRed, fontSize = 28.sp),
                onClick = onClearClick,
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.parentheses),
                contentDescription = stringResource(R.string.cd_parentheses),
                style = TextStyle(color = CalculatorPurple, fontSize = 28.sp),
                onClick = {}, // Logic not implemented yet
            )
            CalculatorButton(
                modifier = buttonModifier,
                text = stringResource(R.string.percent),
                contentDescription = stringResource(R.string.cd_percent),
                style = TextStyle(color = CalculatorPurple, fontSize = 28.sp),
                onClick = onPercentageClick,
            )
            CalculatorButton(
                modifier = buttonModifier,
                text = stringResource(R.string.divide),
                contentDescription = stringResource(R.string.cd_divide),
                style = TextStyle(color = CalculatorPurple, fontSize = 32.sp),
                onClick = onOperatorClick,
                param = "/",
            )
        }

        // Row 2: 7, 8, 9, x
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = buttonModifier,
                text = stringResource(R.string.num7),
                onClick = onNumberClick,
                param = "7",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num8),
                onClick = onNumberClick,
                param = "8",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num9),
                onClick = onNumberClick,
                param = "9",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.multiply),
                contentDescription = stringResource(R.string.cd_multiply),
                style = TextStyle(color = CalculatorPurple, fontSize = 32.sp),
                onClick = onOperatorClick,
                param = "*",
            )
        }

        // Row 3: 4, 5, 6, -
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num4),
                onClick = onNumberClick,
                param = "4",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num5),
                onClick = onNumberClick,
                param = "5",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num6),
                onClick = onNumberClick,
                param = "6",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.subtract),
                contentDescription = stringResource(R.string.cd_subtract),
                style = TextStyle(color = CalculatorPurple, fontSize = 32.sp),
                onClick = onOperatorClick,
                param = "-",
            )
        }

        // Row 4: 1, 2, 3, +
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num1),
                onClick = onNumberClick,
                param = "1",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num2),
                onClick = onNumberClick,
                param = "2",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num3),
                onClick = onNumberClick,
                param = "3",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.add),
                contentDescription = stringResource(R.string.cd_add),
                style = TextStyle(color = CalculatorPurple, fontSize = 32.sp),
                onClick = onOperatorClick,
                param = "+",
            )
        }

        // Row 5: +/-, 0, ,, =
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.plus_minus),
                contentDescription = stringResource(R.string.cd_plus_minus),
                onClick = onPlusMinusClick,
                style = TextStyle(fontSize = 24.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.num0),
                onClick = onNumberClick,
                param = "0",
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.comma),
                contentDescription = stringResource(R.string.cd_decimal),
                onClick = onDecimalClick,
                style = TextStyle(fontSize = 28.sp),
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = stringResource(R.string.equals),
                contentDescription = stringResource(R.string.cd_equals),
                style = TextStyle(
                    background = CalculatorPurple,
                    color = Color.White,
                    fontSize = 32.sp,
                ),
                onClick = onEqualsClick,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BasicCalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        Column {
            BasicCalculatorKeyboard(
                onClearClick = {},
                onOperatorClick = {},
                onNumberClick = {},
                onPercentageClick = {},
                onPlusMinusClick = {},
                onDecimalClick = {},
                onEqualsClick = {},
            )
        }
    }
}
