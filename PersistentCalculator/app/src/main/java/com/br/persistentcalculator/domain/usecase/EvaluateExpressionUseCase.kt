package com.br.persistentcalculator.domain.usecase

import com.br.persistentcalculator.domain.model.Operation
import com.br.persistentcalculator.domain.repository.CalculatorRepository

class EvaluateExpressionUseCase(
    private val repository: CalculatorRepository
) {
    suspend operator fun invoke(expression: String): Operation {
        return repository.evaluateExpression(expression)
    }
}