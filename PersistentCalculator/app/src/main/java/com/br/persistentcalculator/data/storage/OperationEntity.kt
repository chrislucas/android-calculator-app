package com.br.persistentcalculator.data.storage

data class OperationEntity(
    val id: Long,
    val expression: String,
    val reversePolishNotation: String,
    val result: Double?
)