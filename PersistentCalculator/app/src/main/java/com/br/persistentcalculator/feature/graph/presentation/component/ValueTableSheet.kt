package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PlotPalette
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.core.ui.format.listText
import com.br.persistentcalculator.feature.graph.domain.model.ValueTableRow
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TableEvent
import com.br.persistentcalculator.feature.graph.presentation.state.TableInputError
import com.br.persistentcalculator.feature.graph.presentation.state.ValueTableUi
import java.math.BigDecimal

/** Tabela de valores (spec 12, R2) numa *bottom sheet*. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ValueTableSheet(table: ValueTableUi, onEvent: (GraphUiEvent) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = { onEvent(TableEvent.Dismissed) },
        sheetState = rememberFullSheetState(),
        containerColor = CalculatorTheme.colors.keySurface,
        modifier = Modifier.testTag(SemanticsTags.GRAPH_TABLE_SHEET),
    ) {
        ValueTableContent(table, onEvent)
    }
}

/**
 * Campos de início e passo (teclado numérico; `.` ou `,`) e a tabela `x | f₁(x) | f₂(x) …`, uma coluna por função visível.
 * `x` sai exato (`0,3`, nunca `0,30000000000000004`); os valores com 6 algarismos significativos e `indefinido` onde a
 * função não está definida. Entrada inválida mostra o erro e esvazia a tabela. Mais de 200 linhas: só as primeiras, com aviso.
 */
@Composable
internal fun ValueTableContent(table: ValueTableUi, onEvent: (GraphUiEvent) -> Unit, modifier: Modifier = Modifier) {
    val formatter = rememberPointFormatter()
    val scroll = rememberScrollState()
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        Text(
            text = stringResource(R.string.graph_value_table),
            style = MaterialTheme.typography.titleMedium,
            color = CalculatorTheme.colors.content,
            modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
        )
        TableInputs(table, onEvent)
        TableMessage(table)
        Row(Modifier.horizontalScroll(scroll).padding(top = 8.dp)) {
            Column(Modifier.width(TableLayout.X_WIDTH + TableLayout.VALUE_WIDTH * table.colorIndexes.size)) {
                TableHeader(table.colorIndexes)
                HorizontalDivider(color = CalculatorTheme.colors.divider)
                LazyColumn(Modifier.heightIn(max = TableLayout.MAX_HEIGHT)) {
                    itemsIndexed(table.rows) { index, row -> TableRow(row, index, table.colorIndexes, formatter) }
                }
            }
        }
    }
}

@Composable
private fun TableInputs(table: ValueTableUi, onEvent: (GraphUiEvent) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = table.startText,
            onValueChange = { onEvent(TableEvent.StartChanged(it)) },
            label = { Text(stringResource(R.string.graph_table_start)) },
            isError = table.error == TableInputError.INVALID_START,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).testTag(SemanticsTags.GRAPH_TABLE_START),
        )
        OutlinedTextField(
            value = table.stepText,
            onValueChange = { onEvent(TableEvent.StepChanged(it)) },
            label = { Text(stringResource(R.string.graph_table_step)) },
            isError = table.error == TableInputError.INVALID_STEP,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).testTag(SemanticsTags.GRAPH_TABLE_STEP),
        )
    }
}

/** O erro da entrada, a falta de funções ou o aviso de truncamento; nada quando a tabela está completa. */
@Composable
private fun TableMessage(table: ValueTableUi) {
    val (text, tag, isError) = when {
        table.error == TableInputError.INVALID_START -> Triple(
            stringResource(R.string.graph_table_invalid_start),
            SemanticsTags.GRAPH_TABLE_ERROR,
            true,
        )

        table.error == TableInputError.INVALID_STEP -> Triple(
            stringResource(R.string.graph_table_invalid_step),
            SemanticsTags.GRAPH_TABLE_ERROR,
            true,
        )

        table.colorIndexes.isEmpty() -> Triple(stringResource(R.string.graph_table_no_functions), SemanticsTags.GRAPH_TABLE_ERROR, false)

        table.isTruncated -> Triple(
            pluralStringResource(R.plurals.graph_table_truncated, table.rows.size, table.rows.size),
            SemanticsTags.GRAPH_TABLE_TRUNCATED,
            false,
        )

        else -> return
    }
    Text(
        text = text,
        color = if (isError) CalculatorTheme.colors.error else CalculatorTheme.colors.contentMuted,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 4.dp).testTag(tag),
    )
}

@Composable
private fun TableHeader(colorIndexes: List<Int>) {
    val colors = PlotPalette.colorsFor(CalculatorTheme.colors.background)
    Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        TableCell(stringResource(R.string.graph_table_x_header), TableLayout.X_WIDTH)
        colorIndexes.forEach { colorIndex ->
            Row(Modifier.width(TableLayout.VALUE_WIDTH), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(colors[colorIndex.mod(colors.size)], CircleShape))
                Text(
                    text = stringResource(R.string.graph_table_function_header, functionLabel(colorIndex + 1)),
                    color = CalculatorTheme.colors.contentMuted,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

/** Linha lida de uma vez: "x igual a 0,5: função 1 igual a 0,25, função 2 igual a indefinido". */
@Composable
private fun TableRow(row: ValueTableRow, index: Int, colorIndexes: List<Int>, formatter: NumberFormatter) {
    val undefined = stringResource(R.string.graph_trace_undefined)
    val x = formatter.formatFullResult(row.x)
    val values = row.values.map { plotValueText(it, formatter) ?: undefined }
    val spoken = values.mapIndexed { column, value ->
        stringResource(R.string.cd_function_equals, (colorIndexes.getOrElse(column) { column } + 1).toString(), value)
    }
    val description = stringResource(R.string.cd_table_row, x, listText(spoken))
    Row(
        modifier = Modifier
            .heightIn(min = 36.dp)
            // A tag antes do clearAndSetSemantics: depois dele, ela seria apagada junto com a semântica dos filhos.
            .testTag(SemanticsTags.GRAPH_TABLE_ROW_PREFIX + index)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TableCell(x, TableLayout.X_WIDTH)
        values.forEach { TableCell(it, TableLayout.VALUE_WIDTH) }
    }
}

@Composable
private fun TableCell(text: String, width: Dp) {
    Text(text = text, color = CalculatorTheme.colors.content, maxLines = 1, modifier = Modifier.width(width).padding(end = 8.dp))
}

private object TableLayout {
    val X_WIDTH = 96.dp
    val VALUE_WIDTH = 120.dp
    val MAX_HEIGHT = 360.dp
}

@PreviewLightDark
@Composable
private fun ValueTableContentPreview() {
    val rows = (0..10).map { k ->
        val x = BigDecimal("-1").add(BigDecimal("0.2").multiply(BigDecimal(k)))
        ValueTableRow(x, listOf(x.toDouble() * x.toDouble(), kotlin.math.sqrt(x.toDouble())))
    }
    PersistentCalculatorTheme {
        Surface(color = CalculatorTheme.colors.keySurface) {
            ValueTableContent(ValueTableUi("-1", "0.2", null, listOf(0, 1), rows, isTruncated = false), onEvent = {})
        }
    }
}

@PreviewLightDark
@Composable
private fun ValueTableContentErrorPreview() {
    PersistentCalculatorTheme {
        Surface(color = CalculatorTheme.colors.keySurface) {
            ValueTableContent(
                ValueTableUi(
                    "-1",
                    "0",
                    TableInputError.INVALID_STEP,
                    listOf(0),
                    emptyList(),
                    isTruncated = false,
                ),
                onEvent = {
                },
            )
        }
    }
}
