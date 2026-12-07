package com.br.persistentcalculator.feature.history.presentation.mapper

import com.br.persistentcalculator.core.common.TimeProvider
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.model.OperationWithChildCount
import com.br.persistentcalculator.feature.history.presentation.state.DayLabel
import com.br.persistentcalculator.feature.history.presentation.state.HistorySectionUi
import com.br.persistentcalculator.feature.history.presentation.state.OperationDetailUi
import com.br.persistentcalculator.feature.history.presentation.state.OperationItemUi
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Agrupa as operações por dia no fuso [zoneId] (spec 07, R1.1): seções e itens da mais recente para a mais antiga.
 * "Hoje" vem de [timeProvider] a cada chamada, então mapear de novo depois da meia-noite troca Hoje por Ontem.
 * Regra pura: a UI só escreve os rótulos e formata números, datas e horas no locale.
 */
class HistorySectionMapper(private val zoneId: ZoneId, private val timeProvider: TimeProvider) {
    fun toSections(operations: List<OperationWithChildCount>): List<HistorySectionUi> {
        val today = localDateTime(timeProvider.nowMillis()).toLocalDate()
        return operations
            .sortedByDescending { it.operation.timestamp }
            .map { counted -> localDateTime(counted.operation.timestamp) to counted }
            .groupBy(keySelector = { (dateTime, _) ->
                dateTime.toLocalDate()
            }, valueTransform = { (dateTime, counted) -> counted.operation.toItem(dateTime, counted.childCount) })
            .map { (date, items) -> HistorySectionUi(dayLabel(date, today), items) }
    }

    fun toDetail(operation: Operation): OperationDetailUi = OperationDetailUi(
        id = operation.id,
        expression = operation.expression,
        result = operation.result,
        postfixNotation = operation.postfixNotation,
        angleMode = operation.angleMode,
        dateTime = localDateTime(operation.timestamp),
    )

    private fun localDateTime(epochMillis: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zoneId)

    private fun Operation.toItem(dateTime: LocalDateTime, childCount: Int) = OperationItemUi(
        id = id,
        expression = expression,
        result = result,
        time = dateTime.toLocalTime(),
        isContinuation = parentId != null,
        childCount = childCount,
    )

    private fun dayLabel(date: LocalDate, today: LocalDate): DayLabel = when (date) {
        today -> DayLabel.Today
        today.minusDays(1) -> DayLabel.Yesterday
        else -> DayLabel.Date(date)
    }
}
