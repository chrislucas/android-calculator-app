package com.br.persistentcalculator.domain

data class Operation(
    val id: Long,                           // timestamp
    val expression: String,                 // expressão infix digitada
    val reversePolishNotation: String,
    val result: Double?
)
