package com.br.persistentcalculator.data.storage

class OperationKeyValueStorage: OperationStorage {
    override suspend fun getAll(): List<OperationEntity> {
        return emptyList()
    }

    override suspend fun saveAll(operations: List<OperationEntity>) {

    }
}