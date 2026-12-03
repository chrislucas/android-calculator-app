package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme

@Composable
fun CalculatorKeyboard(
    isScientific: Boolean,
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
    Column(modifier = modifier) {
        if (isScientific) {
            ScientificCalculatorKeyboard(buttonSpacing = 10.dp)
            Spacer(modifier = Modifier.height(20.dp))
        }

        BasicCalculatorKeyboard(
            buttonSpacing = buttonSpacing,
            onClearClick = onClearClick,
            onOperatorClick = onOperatorClick,
            onNumberClick = onNumberClick,
            onPercentageClick = onPercentageClick,
            onPlusMinusClick = onPlusMinusClick,
            onDecimalClick = onDecimalClick,
            onEqualsClick = onEqualsClick,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        Column {
            CalculatorKeyboard(
                isScientific = false,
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

@Preview(showBackground = true)
@Composable
private fun ScientificCalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        Column {
            CalculatorKeyboard(
                isScientific = true,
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
