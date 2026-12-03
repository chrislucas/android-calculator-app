package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBeige
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme

@Composable
fun DisplayOperation(expression: String, result: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = expression,
            style = TextStyle(
                color = CalculatorBeige,
                fontSize = 80.sp,
                fontWeight = FontWeight.Light,
                textAlign = TextAlign.End,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = result,
            style = TextStyle(
                color = CalculatorBeige,
                fontSize = 40.sp,
                fontWeight = FontWeight.Light,
                textAlign = TextAlign.End,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0.6f)
                .padding(bottom = 32.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DisplayOperationPreview() {
    PersistentCalculatorTheme {
        Box(
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp),
        ) {
            DisplayOperation(
                expression = "125 + 350",
                result = "475",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
