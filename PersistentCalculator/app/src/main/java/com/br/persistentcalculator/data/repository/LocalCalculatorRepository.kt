package com.br.persistentcalculator.data.repository

import com.br.persistentcalculator.domain.model.Operation
import com.br.persistentcalculator.domain.repository.CalculatorRepository

class LocalCalculatorRepository: CalculatorRepository {
    override suspend fun evaluateExpression(expression: String): Operation {
        return Operation(1L, "")
    }

    override suspend fun getHistory(): List<Operation> {
        TODO("Not yet implemented")
    }

    override suspend fun saveOnExit(operations: List<Operation>) {
        TODO("Not yet implemented")
    }
}