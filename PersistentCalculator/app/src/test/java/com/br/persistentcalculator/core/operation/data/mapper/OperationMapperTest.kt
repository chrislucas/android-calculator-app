package com.br.persistentcalculator.core.operation.data.mapper

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.operation.domain.model.Operation
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class OperationMapperTest {
    private val operation = Operation(
        id = "id-1",
        parentId = "id-0",
        timestamp = 1_700_000_000_000L,
        expression = "2(3+4)",
        postfixNotation = "2 3 4 + ×",
        result = BigDecimal("14"),
        angleMode = AngleMode.RAD,
    )

    @Test
    fun `given operation when mapped to entity and back then it is identical`() {
        val entity = OperationMapper.toEntity(operation)

        assertEquals("RAD", entity.angleMode)
        assertEquals("2 3 4 + ×", entity.postfix)
        assertEquals(operation, OperationMapper.toDomain(entity))
    }

    @Test
    fun `given 34 digit result and other scales when round tripped then value and scale are kept`() {
        val results = listOf(
            BigDecimal("0.3333333333333333333333333333333333"),
            BigDecimal("-1234567890123456789012345678901234"),
            BigDecimal("1E+50"),
            BigDecimal("2.50"),
            BigDecimal("-1.5E-10"),
        )
        results.forEach { result ->
            val back = OperationMapper.toDomain(OperationMapper.toEntity(operation.copy(result = result))).result

            assertEquals(result.toString(), result, back)
        }
    }

    @Test
    fun `given root operation when round tripped then parent stays null`() {
        val root = operation.copy(parentId = null, angleMode = AngleMode.DEG)

        assertEquals(root, OperationMapper.toDomain(OperationMapper.toEntity(root)))
    }
}
