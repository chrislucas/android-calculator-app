package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi

/**
 * Lista de funções (R1.1) com os atalhos da função em edição (R1.2). O cursor de cada campo é estado de UI: o texto vai
 * para o ViewModel a cada mudança, e o chip insere na posição do cursor.
 */
@Composable
internal fun FunctionInputList(
    functions: List<FunctionInputUi>,
    canAddFunction: Boolean,
    onEvent: (GraphUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editing = remember { mutableStateMapOf<String, TextFieldValue>() }
    var focusedId by rememberSaveable { mutableStateOf<String?>(null) }
    fun valueOf(function: FunctionInputUi) = editing[function.id] ?: TextFieldValue(function.text, TextRange(function.text.length))
    fun change(function: FunctionInputUi, value: TextFieldValue) {
        editing[function.id] = value
        if (value.text != function.text) onEvent(FunctionEvent.TextChanged(function.id, value.text))
    }

    Column(modifier = modifier) {
        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
            if (functions.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.graph_no_functions),
                        color = CalculatorTheme.colors.contentMuted,
                        modifier = Modifier.padding(16.dp).testTag(SemanticsTags.GRAPH_NO_FUNCTIONS),
                    )
                }
            }
            items(functions, key = { it.id }) { function ->
                FunctionInputRow(
                    function = function,
                    value = valueOf(function),
                    onValueChange = { change(function, it) },
                    onFocus = { focusedId = function.id },
                    onEvent = onEvent,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            if (canAddFunction) {
                item {
                    TextButton(
                        onClick = { onEvent(FunctionEvent.AddClicked) },
                        modifier = Modifier.padding(horizontal = 8.dp).testTag(SemanticsTags.GRAPH_ADD_FUNCTION),
                    ) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = CalculatorTheme.colors.accent)
                        Text(
                            stringResource(R.string.graph_add_function),
                            color = CalculatorTheme.colors.accent,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }
        }
        functions.firstOrNull { it.id == focusedId }?.let { focused ->
            InsertChips(onInsert = { snippet ->
                change(focused, valueOf(focused).inserting(snippet))
            }, modifier = Modifier.padding(vertical = 4.dp))
        }
    }
}

@PreviewLightDark
@Composable
private fun FunctionInputListPreview() {
    PersistentCalculatorTheme {
        Surface {
            FunctionInputList(
                functions = listOf(
                    FunctionInputUi("a", "sin(x)", 0, isVisible = true, error = null, revision = 1),
                    FunctionInputUi("b", "x^2", 1, isVisible = true, error = null, revision = 1),
                    FunctionInputUi("c", "tan(x)", 2, isVisible = false, error = null, revision = 1),
                ),
                canAddFunction = true,
                onEvent = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun FunctionInputListEmptyPreview() {
    PersistentCalculatorTheme { Surface { FunctionInputList(functions = emptyList(), canAddFunction = true, onEvent = {}) } }
}
