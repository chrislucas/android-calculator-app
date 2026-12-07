package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.analysis.ValueTableBuilder
import com.br.persistentcalculator.feature.graph.domain.model.AxisScale
import com.br.persistentcalculator.feature.graph.presentation.state.TableInputError
import com.br.persistentcalculator.feature.graph.presentation.state.ValueTableUi
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Campos da tabela aberta; [end] é a maior marca visível de `x` quando ela foi aberta. */
internal data class TableInput(val startText: String, val stepText: String, val end: BigDecimal)

/**
 * Tabela de valores (spec 12, R2), dona do [GraphViewModel]. Abre com início na menor marca visível de `x` e passo igual
 * ao das marcas, até a maior marca. Os campos aceitam `.` ou `,` e o sinal `-` ou `−`; passo tem de ser > 0.
 */
internal class GraphValueTable(private val builder: ValueTableBuilder) {
    private val _input = MutableStateFlow<TableInput?>(null)
    val input: StateFlow<TableInput?> = _input.asStateFlow()

    fun open(xAxis: AxisScale) {
        val ticks = xAxis.ticks
        if (ticks.isEmpty()) return
        _input.value = TableInput(
            startText = plain(BigDecimal(ticks.first().label)),
            stepText = plain(BigDecimal.valueOf(xAxis.step)),
            end = BigDecimal(ticks.last().label),
        )
    }

    fun close() {
        _input.value = null
    }

    fun changeStart(text: String) {
        _input.value = _input.value?.copy(startText = text)
    }

    fun changeStep(text: String) {
        _input.value = _input.value?.copy(stepText = text)
    }

    /** A tabela das funções desenhadas, ou o erro da entrada (com a tabela vazia). */
    fun toUi(input: TableInput?, inputs: List<PlotInput>, angleMode: AngleMode): ValueTableUi? {
        input ?: return null
        val start = parse(input.startText)
        val step = parse(input.stepText)
        val error = when {
            start == null -> TableInputError.INVALID_START
            step == null || step.signum() <= 0 -> TableInputError.INVALID_STEP
            else -> null
        }
        val table = if (start != null && step != null && error == null) {
            builder.build(inputs.map { it.toPlotFunction() }, start, step, input.end, angleMode)
        } else {
            null
        }
        return ValueTableUi(
            startText = input.startText,
            stepText = input.stepText,
            error = error,
            colorIndexes = inputs.map { it.colorIndex },
            rows = table?.rows.orEmpty(),
            isTruncated = table?.isTruncated ?: false,
        )
    }

    private fun parse(text: String): BigDecimal? =
        text.trim().replace(',', '.').replace('−', '-').takeIf { it.isNotEmpty() }?.toBigDecimalOrNull()

    private fun plain(value: BigDecimal): String = value.stripTrailingZeros().toPlainString()
}
