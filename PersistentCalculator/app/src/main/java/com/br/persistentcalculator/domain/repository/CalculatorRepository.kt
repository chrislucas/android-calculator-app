package com.br.persistentcalculator.domain.repository

import com.br.persistentcalculator.domain.model.Operation

interface CalculatorRepository {
    suspend fun evaluateExpression(expression: String): Operation

    suspend fun getHistory(): List<Operation>

    suspend fun saveOnExit(operations: List<Operation>)
}
