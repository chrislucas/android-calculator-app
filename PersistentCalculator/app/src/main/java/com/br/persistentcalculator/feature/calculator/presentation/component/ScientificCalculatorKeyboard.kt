package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.component.CalculatorButton
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBeige

@Composable
fun ScientificCalculatorKeyboard(modifier: Modifier = Modifier, buttonSpacing: Dp = 10.dp) {
    // Scientific Keyboard Calculator
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(buttonSpacing),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            ScientificButton(stringResource(R.string.arrows), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.rad), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.sqrt), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.abs), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            ScientificButton(stringResource(R.string.sin), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.cos), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.tan), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.pi), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            ScientificButton(stringResource(R.string.ln), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.log), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.inv), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.e), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            ScientificButton(stringResource(R.string.exp), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.pow2), modifier = Modifier.weight(1f))
            ScientificButton(stringResource(R.string.powy), modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun ScientificButton(text: String, modifier: Modifier = Modifier) {
    CalculatorButton(
        text = text,
        style = TextStyle(color = CalculatorBeige, fontSize = 16.sp),
        onClick = {},
        modifier = modifier,
    )
}
