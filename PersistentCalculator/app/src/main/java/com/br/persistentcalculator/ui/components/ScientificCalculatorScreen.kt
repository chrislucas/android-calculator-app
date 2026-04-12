package com.br.persistentcalculator.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Deprecated(
    message = "Use CalculatorScreen with CalculatorKeyboard instead",
    replaceWith = ReplaceWith("CalculatorScreen(modifier)")
)
@Composable
fun ScientificCalculatorScreen(
    modifier: Modifier = Modifier,
) {
    CalculatorScreen(modifier = modifier)
}
