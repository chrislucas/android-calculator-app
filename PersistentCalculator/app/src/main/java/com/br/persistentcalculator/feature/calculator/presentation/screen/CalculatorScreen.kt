package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.component.CalculatorIconButton
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBeige
import com.br.persistentcalculator.core.designsystem.theme.CalculatorPurple
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.component.CalculatorKeyboard
import com.br.persistentcalculator.feature.calculator.presentation.component.DisplayOperation

@Composable
fun CalculatorScreen(
    modifier: Modifier = Modifier,
    onHistoryClick: () -> Unit = {},
    onRulerClick: () -> Unit = {},
    onBackspaceClick: () -> Unit = {},
    onNumberClick: (String) -> Unit = {},
    onOperatorClick: (String) -> Unit = {},
    onClearClick: () -> Unit = {},
    onEqualsClick: () -> Unit = {},
    onPlusMinusClick: () -> Unit = {},
    onPercentageClick: () -> Unit = {},
    onDecimalClick: () -> Unit = {},
) {
    var isScientific by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .testTag(SemanticsTags.CALCULATOR_SCREEN)
            .fillMaxSize()
            .background(CalculatorBackground)
            .padding(16.dp),
    ) {
        Spacer(modifier = Modifier.weight(1f))

        DisplayOperation(
            expression = "0",
            result = "0",
            modifier = Modifier.fillMaxWidth(),
        )

        // Toolbar
        CalculatorToolbarMode(
            isScientific = isScientific,
            onHistoryClick = onHistoryClick,
            onRulerClick = onRulerClick,
            onScientificClick = { isScientific = !isScientific },
            onBackspaceClick = onBackspaceClick,
        )

        HorizontalDivider(
            modifier = Modifier.padding(bottom = 24.dp),
            thickness = 0.5.dp,
            color = Color.DarkGray,
        )

        // Keyboard area
        CalculatorKeyboard(
            isScientific = isScientific,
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

@Composable
fun CalculatorToolbarMode(
    isScientific: Boolean,
    onHistoryClick: () -> Unit,
    onRulerClick: () -> Unit,
    onScientificClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CalculatorIconButton(
                onClick = onHistoryClick,
                backgroundColor = Color.Transparent,
                contentDescription = stringResource(R.string.history),
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_history),
                        contentDescription = null,
                        tint = CalculatorBeige,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
            CalculatorIconButton(
                onClick = onRulerClick,
                backgroundColor = Color.Transparent,
                contentDescription = stringResource(R.string.ruler),
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ruler),
                        contentDescription = null,
                        tint = CalculatorBeige,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
            CalculatorIconButton(
                onClick = onScientificClick,
                backgroundColor = Color.Transparent,
                contentDescription = stringResource(R.string.scientific),
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_scientific),
                        contentDescription = null,
                        tint = if (isScientific) CalculatorPurple else CalculatorBeige,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
        }
        CalculatorIconButton(
            onClick = onBackspaceClick,
            backgroundColor = Color.Transparent,
            contentDescription = stringResource(R.string.backspace),
            icon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_backspace),
                    contentDescription = null,
                    tint = CalculatorBeige,
                    modifier = Modifier.size(20.dp),
                )
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CalculatorScreenPreview() {
    PersistentCalculatorTheme {
        CalculatorScreen()
    }
}

@Preview(showBackground = true)
@Composable
private fun CalculatorToolbarModePreview() {
    PersistentCalculatorTheme {
        Column(
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp),
        ) {
            CalculatorToolbarMode(
                isScientific = false,
                onHistoryClick = {},
                onRulerClick = {},
                onScientificClick = {},
                onBackspaceClick = {},
            )
            Spacer(modifier = Modifier.height(16.dp))
            CalculatorToolbarMode(
                isScientific = true,
                onHistoryClick = {},
                onRulerClick = {},
                onScientificClick = {},
                onBackspaceClick = {},
            )
        }
    }
}
