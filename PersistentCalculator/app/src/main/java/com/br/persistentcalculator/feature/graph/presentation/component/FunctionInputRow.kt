package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorRed
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PlotPalette
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.error.ExpressionErrorMessages
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi

/**
 * Uma função (R1.1, R1.3): ponto na cor e rótulo `fₙ`, campo de texto, erro do motor abaixo dele, mostrar/ocultar e
 * remover. O leitor de tela ouve "função n" no campo; o rótulo visual fica fora da árvore para não repetir.
 */
@Composable
internal fun FunctionInputRow(
    function: FunctionInputUi,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onFocus: () -> Unit,
    onEvent: (GraphUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = PlotPalette.color(function.colorIndex, CalculatorBackground)
    val name = stringResource(R.string.graph_function_name, function.labelNumber)
    val error = function.error?.let(ExpressionErrorMessages::messageFor)
    Row(modifier = modifier, verticalAlignment = Alignment.Top) {
        Row(
            modifier = Modifier.padding(top = 18.dp, end = 8.dp).clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(12.dp).background(if (function.isVisible) color else color.copy(alpha = 0.3f), CircleShape))
            Text(
                text = functionLabel(function.labelNumber),
                color = Color.White,
                fontSize = 18.sp,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { if (it.isFocused) onFocus() }
                .semantics { contentDescription = name }
                .testTag(SemanticsTags.GRAPH_FUNCTION_FIELD_PREFIX + function.id),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.graph_function_hint)) },
            isError = error != null,
            supportingText = error?.let {
                {
                    Text(
                        text = stringResource(it.resId, *it.formatArgs.toTypedArray()),
                        modifier = Modifier.testTag(SemanticsTags.GRAPH_FUNCTION_ERROR_PREFIX + function.id),
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = color,
                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                cursorColor = color,
                focusedPlaceholderColor = Color.White.copy(alpha = 0.4f),
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.4f),
                errorBorderColor = CalculatorRed,
                errorSupportingTextColor = CalculatorRed,
                errorTextColor = Color.White,
                errorCursorColor = CalculatorRed,
            ),
        )
        IconButton(
            onClick = { onEvent(FunctionEvent.VisibilityToggled(function.id)) },
            modifier = Modifier.testTag(SemanticsTags.GRAPH_FUNCTION_VISIBILITY_PREFIX + function.id),
        ) {
            Icon(
                painter = painterResource(if (function.isVisible) R.drawable.ic_visibility else R.drawable.ic_visibility_off),
                contentDescription = stringResource(
                    if (function.isVisible) R.string.cd_hide_function else R.string.cd_show_function,
                    function.labelNumber,
                ),
                tint = Color.White,
            )
        }
        IconButton(
            onClick = { onEvent(FunctionEvent.RemoveClicked(function.id)) },
            modifier = Modifier.testTag(SemanticsTags.GRAPH_FUNCTION_REMOVE_PREFIX + function.id),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.cd_remove_function, function.labelNumber),
                tint = Color.White,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun FunctionInputRowPreview() {
    val function = FunctionInputUi("a", "sin(x)", colorIndex = 0, isVisible = true, error = null, revision = 1)
    PersistentCalculatorTheme {
        FunctionInputRow(function, TextFieldValue(function.text, TextRange(6)), onValueChange = {}, onFocus = {}, onEvent = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun FunctionInputRowErrorPreview() {
    val function = FunctionInputUi("b", "x^", 1, isVisible = true, error = SyntaxError.MissingOperand(2, isIncomplete = true), revision = 0)
    PersistentCalculatorTheme {
        FunctionInputRow(function, TextFieldValue(function.text), onValueChange = {}, onFocus = {}, onEvent = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun FunctionInputRowHiddenPreview() {
    val function = FunctionInputUi("c", "x^2", 2, isVisible = false, error = null, revision = 1)
    PersistentCalculatorTheme {
        FunctionInputRow(function, TextFieldValue(function.text), onValueChange = {}, onFocus = {}, onEvent = {})
    }
}
