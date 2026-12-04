package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent

/** Teclado da calculadora: o básico ocupa a altura que sobra; o científico (spec 04) entra acima dele. */
@Composable
fun CalculatorKeyboard(
    isScientific: Boolean,
    onEvent: (CalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    buttonSpacing: Dp = 16.dp,
) {
    Column(modifier = modifier) {
        if (isScientific) {
            ScientificCalculatorKeyboard(buttonSpacing = 10.dp)
            Spacer(modifier = Modifier.height(20.dp))
        }
        BasicCalculatorKeyboard(onEvent = onEvent, buttonSpacing = buttonSpacing, modifier = Modifier.weight(1f))
    }
}

@Preview
@Composable
private fun CalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        CalculatorKeyboard(
            isScientific = false,
            onEvent = {},
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp)
                .height(480.dp),
        )
    }
}

@Preview
@Composable
private fun ScientificCalculatorKeyboardPreview() {
    PersistentCalculatorTheme {
        CalculatorKeyboard(
            isScientific = true,
            onEvent = {},
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp)
                .height(720.dp),
        )
    }
}
