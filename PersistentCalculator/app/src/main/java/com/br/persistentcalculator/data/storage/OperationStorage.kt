package com.br.persistentcalculator.data.storage

interface OperationStorage {
    suspend fun getAll(): List<OperationEntity>

    suspend fun saveAll(operations: List<OperationEntity>)
}
