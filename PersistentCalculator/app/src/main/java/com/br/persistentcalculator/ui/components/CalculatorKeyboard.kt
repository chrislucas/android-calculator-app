package com.br.persistentcalculator.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.ui.theme.PersistentCalculatorTheme

@Composable
fun ColumnScope.CalculatorKeyboard(
    isScientific: Boolean,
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
    Column(modifier = modifier) {
        if (isScientific) {
            ScientificCalculatorKeyboard(buttonSpacing = 10.dp)
            Spacer(modifier = Modifier.height(20.dp))
        }

        BasicCalculatorKeyboard(
            buttonSpacing = buttonSpacing,
            onClearClicked = onClearClicked,
            onOperatorClicked = onOperatorClicked,
            onNumberClicked = onNumberClicked,
            onPercentageClicked = onPercentageClicked,
            onPlusMinusClicked = onPlusMinusClicked,
            onDecimalClicked = onDecimalClicked,
            onEqualsClicked = onEqualsClicked,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        Column {
            CalculatorKeyboard(
                isScientific = false,
                onClearClicked = {},
                onOperatorClicked = {},
                onNumberClicked = {},
                onPercentageClicked = {},
                onPlusMinusClicked = {},
                onDecimalClicked = {},
                onEqualsClicked = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ScientificCalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        Column {
            CalculatorKeyboard(
                isScientific = true,
                onClearClicked = {},
                onOperatorClicked = {},
                onNumberClicked = {},
                onPercentageClicked = {},
                onPlusMinusClicked = {},
                onDecimalClicked = {},
                onEqualsClicked = {},
            )
        }
    }
}
