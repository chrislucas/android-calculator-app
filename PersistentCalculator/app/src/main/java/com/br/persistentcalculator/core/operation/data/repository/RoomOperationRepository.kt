package com.br.persistentcalculator.core.operation.data.repository

import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.common.TimeProvider
import com.br.persistentcalculator.core.operation.data.local.OperationDao
import com.br.persistentcalculator.core.operation.data.mapper.OperationMapper
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class RoomOperationRepository(
    private val dao: OperationDao,
    private val idProvider: IdProvider,
    private val timeProvider: TimeProvider,
    private val ioDispatcher: CoroutineDispatcher,
) : OperationRepository {
    override suspend fun record(newOperation: NewOperation): Operation = withContext(ioDispatcher) {
        // O pai pode ter sido apagado no histórico depois do `=`: a conta vira raiz em vez de violar a chave estrangeira.
        val parentId = newOperation.parentId?.takeIf { dao.getById(it) != null }
        val operation = newOperation.copy(parentId = parentId).toOperation(id = idProvider.newId(), timestamp = timeProvider.nowMillis())
        dao.insert(OperationMapper.toEntity(operation))
        operation
    }

    override fun observeAll(): Flow<List<Operation>> =
        dao.observeAll().map { entities -> entities.map(OperationMapper::toDomain) }.flowOn(ioDispatcher)

    override suspend fun getById(id: String): Operation? = withContext(ioDispatcher) { dao.getById(id)?.let(OperationMapper::toDomain) }

    override fun observeById(id: String): Flow<Operation?> =
        dao.observeById(id).map { entity -> entity?.let(OperationMapper::toDomain) }.flowOn(ioDispatcher)

    override suspend fun getChildren(id: String): List<Operation> =
        withContext(ioDispatcher) { dao.getChildren(id).map(OperationMapper::toDomain) }

    override suspend fun getLineage(id: String): List<Operation> =
        withContext(ioDispatcher) { dao.getLineage(id, MAX_LINEAGE_DEPTH).map(OperationMapper::toDomain) }

    override suspend fun delete(id: String) = withContext(ioDispatcher) { dao.deleteById(id) }

    override suspend fun deleteAll() = withContext(ioDispatcher) { dao.deleteAll() }

    companion object {
        /** Defesa contra ciclo na linhagem; cadeias reais são bem menores. */
        const val MAX_LINEAGE_DEPTH = 1000
    }
}
