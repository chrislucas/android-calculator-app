package com.br.persistentcalculator.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.br.persistentcalculator.ui.theme.CalculatorPurple
import com.br.persistentcalculator.ui.theme.CalculatorRed
import com.br.persistentcalculator.ui.theme.PersistentCalculatorTheme

@Composable
fun ColumnScope.BasicCalculatorKeyboard(
    modifier: Modifier = Modifier,
    buttonSpacing: Dp = 16.dp,
    onClearClicked: () -> Unit,
    onOperatorClicked: (String) -> Unit,
    onNumberClicked: (String) -> Unit,
    onPercentageClicked: () -> Unit,
    onPlusMinusClicked: () -> Unit,
    onDecimalClicked: () -> Unit,
    onEqualsClicked: () -> Unit,
) {
    val buttonModifier = Modifier
        .aspectRatio(1f)
        .weight(1f)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(buttonSpacing)
    ) {
        // Row 1: C, (), %, /
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "C",
                style = TextStyle(color = CalculatorRed, fontSize = 28.sp),
                onClick = onClearClicked
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "( )",
                style = TextStyle(color = CalculatorPurple, fontSize = 28.sp),
                onClick = {} // Logic not implemented yet
            )
            CalculatorButton(
                modifier = buttonModifier,
                text = "%",
                style = TextStyle(color = CalculatorPurple, fontSize = 28.sp),
                onClick = onPercentageClicked
            )
            CalculatorButton(
                modifier = buttonModifier,
                text = "÷",
                style = TextStyle(color = CalculatorPurple, fontSize = 32.sp),
                onClick = onOperatorClicked,
                param = "/"
            )
        }

        // Row 2: 7, 8, 9, x
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = buttonModifier,
                text = "7",
                onClick = onNumberClicked,
                param = "7",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "8",
                onClick = onNumberClicked,
                param = "8",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "9",
                onClick = onNumberClicked,
                param = "9",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "×",
                style = TextStyle(color = CalculatorPurple, fontSize = 32.sp),
                onClick = onOperatorClicked,
                param = "*"
            )
        }

        // Row 3: 4, 5, 6, -
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "4",
                onClick = onNumberClicked,
                param = "4",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "5",
                onClick = onNumberClicked,
                param = "5",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "6",
                onClick = onNumberClicked,
                param = "6",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "−",
                style = TextStyle(color = CalculatorPurple, fontSize = 32.sp),
                onClick = onOperatorClicked,
                param = "-"
            )
        }

        // Row 4: 1, 2, 3, +
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "1",
                onClick = onNumberClicked,
                param = "1",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "2",
                onClick = onNumberClicked,
                param = "2",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "3",
                onClick = onNumberClicked,
                param = "3",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "+",
                style = TextStyle(color = CalculatorPurple, fontSize = 32.sp),
                onClick = onOperatorClicked,
                param = "+"
            )
        }

        // Row 5: +/-, 0, ,, =
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            val rowScope = this
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "+/−",
                onClick = onPlusMinusClicked,
                style = TextStyle(fontSize = 24.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "0",
                onClick = onNumberClicked,
                param = "0",
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = ",",
                onClick = onDecimalClicked,
                style = TextStyle(fontSize = 28.sp)
            )
            CalculatorButton(
                modifier = with(rowScope) { buttonModifier },
                text = "=",
                style = TextStyle(
                    background = CalculatorPurple,
                    color = Color.White,
                    fontSize = 32.sp
                ),
                onClick = onEqualsClicked
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BasicCalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        Column {
            BasicCalculatorKeyboard(
                onClearClicked = {},
                onOperatorClicked = {},
                onNumberClicked = {},
                onPercentageClicked = {},
                onPlusMinusClicked = {},
                onDecimalClicked = {},
                onEqualsClicked = {}
            )
        }
    }
}
