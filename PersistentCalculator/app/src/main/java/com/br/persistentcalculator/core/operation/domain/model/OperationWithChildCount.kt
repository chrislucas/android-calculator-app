package com.br.persistentcalculator.core.operation.domain.model

/** Operação com o número de filhas diretas (continuações), contado numa consulta agregada (spec 08, R3.2). */
data class OperationWithChildCount(val operation: Operation, val childCount: Int)
