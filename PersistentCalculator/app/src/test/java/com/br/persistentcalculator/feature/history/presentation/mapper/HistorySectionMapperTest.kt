package com.br.persistentcalculator.feature.history.presentation.mapper

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.model.OperationWithChildCount
import com.br.persistentcalculator.core.testing.FakeTimeProvider
import com.br.persistentcalculator.feature.history.presentation.state.DayLabel
import com.br.persistentcalculator.feature.history.presentation.state.HistorySectionUi
import com.br.persistentcalculator.feature.history.presentation.state.OperationDetailUi
import com.br.persistentcalculator.feature.history.presentation.state.OperationItemUi
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class HistorySectionMapperTest {
    private val saoPaulo = ZoneId.of("America/Sao_Paulo")

    /** "Agora" = 2026-12-04 10:00 em São Paulo. */
    private val now = LocalDateTime.of(2026, 12, 4, 10, 0)

    private fun millis(dateTime: LocalDateTime, zone: ZoneId = saoPaulo) = dateTime.atZone(zone).toInstant().toEpochMilli()

    private fun mapper(zone: ZoneId = saoPaulo, nowAt: LocalDateTime = now) =
        HistorySectionMapper(zone, FakeTimeProvider(startMillis = millis(nowAt, saoPaulo)))

    private fun operation(id: String, at: LocalDateTime, parentId: String? = null, result: String = "5") = Operation(
        id = id,
        parentId = parentId,
        timestamp = millis(at),
        expression = "2+3",
        postfixNotation = "2 3 +",
        result = BigDecimal(result),
        angleMode = AngleMode.RAD,
    )

    private fun List<Operation>.counted(): List<OperationWithChildCount> = map { OperationWithChildCount(it, childCount = 0) }

    private fun item(id: String, time: LocalTime, isContinuation: Boolean = false, result: String = "5") =
        OperationItemUi(id, "2+3", BigDecimal(result), time, isContinuation)

    @Test
    fun `given no operations when mapped then there are no sections`() {
        assertEquals(emptyList<HistorySectionUi>(), mapper().toSections(emptyList()))
    }

    @Test
    fun `given operations of today yesterday and older days when mapped then they are grouped newest first`() {
        val operations = listOf(
            operation("today-2", now.minusHours(1)),
            operation("today-1", now.minusHours(2)),
            operation("yesterday", now.minusDays(1)),
            operation("dec-1", LocalDateTime.of(2026, 12, 1, 18, 30)),
            operation("nov-30", LocalDateTime.of(2026, 11, 30, 7, 5)),
        )

        val sections = mapper().toSections(operations.counted())

        assertEquals(
            listOf(
                HistorySectionUi(DayLabel.Today, listOf(item("today-2", LocalTime.of(9, 0)), item("today-1", LocalTime.of(8, 0)))),
                HistorySectionUi(DayLabel.Yesterday, listOf(item("yesterday", LocalTime.of(10, 0)))),
                HistorySectionUi(DayLabel.Date(LocalDate.of(2026, 12, 1)), listOf(item("dec-1", LocalTime.of(18, 30)))),
                HistorySectionUi(DayLabel.Date(LocalDate.of(2026, 11, 30)), listOf(item("nov-30", LocalTime.of(7, 5)))),
            ),
            sections,
        )
    }

    @Test
    fun `given operations out of order when mapped then sections and items come newest first`() {
        val operations = listOf(
            operation("yesterday", now.minusDays(1)),
            operation("today-1", now.minusHours(2)),
            operation("today-2", now.minusHours(1)),
        )

        val sections = mapper().toSections(operations.counted())

        assertEquals(listOf(DayLabel.Today, DayLabel.Yesterday), sections.map { it.day })
        assertEquals(listOf("today-2", "today-1"), sections.first().items.map { it.id })
    }

    @Test
    fun `given operations around midnight when mapped then each falls on its own day`() {
        val justAfterMidnight = LocalDateTime.of(2026, 12, 4, 0, 0)
        val operations = listOf(
            operation("after", justAfterMidnight),
            operation("before", justAfterMidnight.minusNanos(1_000_000)),
        )

        val sections = mapper(nowAt = justAfterMidnight.plusMinutes(1)).toSections(operations.counted())

        assertEquals(
            listOf(
                HistorySectionUi(DayLabel.Today, listOf(item("after", LocalTime.MIDNIGHT))),
                HistorySectionUi(DayLabel.Yesterday, listOf(item("before", LocalTime.of(23, 59, 59, 999_000_000)))),
            ),
            sections,
        )
    }

    @Test
    fun `given the clock crosses midnight when mapped again then today becomes yesterday`() {
        val timeProvider = FakeTimeProvider(startMillis = millis(LocalDateTime.of(2026, 12, 4, 23, 59)))
        val mapper = HistorySectionMapper(saoPaulo, timeProvider)
        val operations = listOf(operation("late", LocalDateTime.of(2026, 12, 4, 23, 0)))

        val before = mapper.toSections(operations.counted()).single().day
        timeProvider.advanceBy(2 * 60_000L)
        val after = mapper.toSections(operations.counted()).single().day

        assertEquals(DayLabel.Today, before)
        assertEquals(DayLabel.Yesterday, after)
    }

    @Test
    fun `given another time zone when mapped then days and times follow that zone`() {
        // 2026-12-04 22:30 em São Paulo (UTC-3) = 2026-12-05 01:30 em UTC.
        val operations = listOf(operation("late", LocalDateTime.of(2026, 12, 4, 22, 30)))
        val utcNow = LocalDateTime.of(2026, 12, 4, 23, 0)

        val sections = mapper(zone = ZoneId.of("UTC"), nowAt = utcNow).toSections(operations.counted())

        assertEquals(listOf(HistorySectionUi(DayLabel.Today, listOf(item("late", LocalTime.of(1, 30))))), sections)
    }

    @Test
    fun `given continuation when mapped then the item is marked and the full result is kept`() {
        val operations = listOf(
            operation("child", now.minusMinutes(1), parentId = "root", result = "0.3333333333333333333333333333333333"),
            operation("root", now.minusMinutes(2)),
        )

        val items = mapper().toSections(operations.counted()).single().items

        assertEquals(listOf(true, false), items.map { it.isContinuation })
        assertEquals(BigDecimal("0.3333333333333333333333333333333333"), items.first().result)
    }

    @Test
    fun `given operations with children when mapped then each item carries its child count`() {
        val operations = listOf(
            OperationWithChildCount(operation("leaf", now.minusMinutes(1), parentId = "parent"), childCount = 0),
            OperationWithChildCount(operation("parent", now.minusMinutes(2)), childCount = 3),
        )

        val items = mapper().toSections(operations).single().items

        assertEquals(listOf("leaf" to 0, "parent" to 3), items.map { it.id to it.childCount })
    }

    @Test
    fun `given operation when mapped to detail then it carries rpn angle mode and local date time`() {
        val detail = mapper().toDetail(operation("op", LocalDateTime.of(2026, 12, 3, 21, 15, 7), result = "12345678901234567890.5"))

        assertEquals(
            OperationDetailUi(
                id = "op",
                expression = "2+3",
                result = BigDecimal("12345678901234567890.5"),
                postfixNotation = "2 3 +",
                angleMode = AngleMode.RAD,
                dateTime = LocalDateTime.of(2026, 12, 3, 21, 15, 7),
            ),
            detail,
        )
    }
}
