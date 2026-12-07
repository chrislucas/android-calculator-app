package com.br.persistentcalculator.feature.history.presentation.mapper

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.model.OperationWithChildCount
import com.br.persistentcalculator.core.testing.FakeTimeProvider
import java.math.BigDecimal
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sanidade de desempenho (spec 07, R5): o agrupamento é a única parte da tela que cresce com o número de operações (roda
 * fora da main a cada mudança do banco); a `LazyColumn` só compõe as linhas visíveis.
 */
class HistorySectionMapperPerformanceTest {
    @Test
    fun `given 5000 operations over 60 days when mapped then it takes less than 50 ms`() {
        val now = 1_796_378_400_000L
        val step = 60L * 24 * 3600 * 1000 / OPERATIONS
        val operations = List(OPERATIONS) { index ->
            OperationWithChildCount(
                Operation(
                    id = "op-$index",
                    parentId = if (index % 3 == 0 && index > 0) "op-${index - 1}" else null,
                    timestamp = now - index * step,
                    expression = "$index×7",
                    postfixNotation = "$index 7 ×",
                    result = BigDecimal(index * 7),
                    angleMode = AngleMode.DEG,
                ),
                childCount = if ((index + 1) % 3 == 0) 1 else 0,
            )
        }
        val mapper = HistorySectionMapper(ZoneId.of("America/Sao_Paulo"), FakeTimeProvider(startMillis = now))
        var sections = 0
        repeat(WARM_UP) { sections += mapper.toSections(operations).size }

        val start = System.nanoTime()
        repeat(RUNS) { sections += mapper.toSections(operations).size }
        val averageMillis = (System.nanoTime() - start) / 1_000_000.0 / RUNS

        assertEquals(61, mapper.toSections(operations).size)
        assertTrue("sections=$sections", sections > 0)
        assertTrue("média de $averageMillis ms por agrupamento", averageMillis < 50.0)
    }

    private companion object {
        const val OPERATIONS = 5_000
        const val WARM_UP = 30
        const val RUNS = 20
    }
}
