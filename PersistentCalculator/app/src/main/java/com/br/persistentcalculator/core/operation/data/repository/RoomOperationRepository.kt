package com.br.persistentcalculator.core.operation.data.repository

import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.common.MonotonicTimeProvider
import com.br.persistentcalculator.core.operation.data.local.OperationDao
import com.br.persistentcalculator.core.operation.data.mapper.OperationMapper
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.model.OperationLineage
import com.br.persistentcalculator.core.operation.domain.model.OperationWithChildCount
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import com.br.persistentcalculator.core.operation.domain.session.SessionOperationLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Operações no Room (spec 05) e na fita da sessão (spec 06). O repositório coordena as duas fontes, sem UseCase: o `record`
 * grava no banco e **depois** na fita, então a fita nunca tem o que o banco não tem (se o `insert` lança, a fita não recebe).
 * O `deleteAll` segue a mesma ordem: limpa o banco e depois a fita. O timestamp vem do [MonotonicTimeProvider]: é a chave da fita e nunca se repete no processo.
 */
internal class RoomOperationRepository(
    private val dao: OperationDao,
    private val sessionLog: SessionOperationLog,
    private val idProvider: IdProvider,
    private val monotonicTime: MonotonicTimeProvider,
    private val ioDispatcher: CoroutineDispatcher,
) : OperationRepository {
    override suspend fun record(newOperation: NewOperation): Operation = withContext(ioDispatcher) {
        // O pai pode ter sido apagado no histórico depois do `=`: a conta vira raiz em vez de violar a chave estrangeira.
        val parentId = newOperation.parentId?.takeIf { dao.getById(it) != null }
        val operation = newOperation.copy(parentId = parentId)
            .toOperation(id = idProvider.newId(), timestamp = monotonicTime.nextTimestamp())
        dao.insert(OperationMapper.toEntity(operation))
        sessionLog.put(operation)
        operation
    }

    override fun observeAll(): Flow<List<Operation>> =
        dao.observeAll().map { entities -> entities.map(OperationMapper::toDomain) }.flowOn(ioDispatcher)

    override fun observeAllWithChildCount(): Flow<List<OperationWithChildCount>> = dao.observeAllWithChildCount()
        .map { rows -> rows.map { OperationWithChildCount(OperationMapper.toDomain(it.operation), it.childCount) } }
        .flowOn(ioDispatcher)

    override suspend fun getById(id: String): Operation? = withContext(ioDispatcher) { dao.getById(id)?.let(OperationMapper::toDomain) }

    override fun observeById(id: String): Flow<Operation?> =
        dao.observeById(id).map { entity -> entity?.let(OperationMapper::toDomain) }.flowOn(ioDispatcher)

    override suspend fun getChildren(id: String): List<Operation> =
        withContext(ioDispatcher) { dao.getChildren(id).map(OperationMapper::toDomain) }

    /** Três leituras (caminho, filhas, irmãs) montadas por [OperationLineage.of]. */
    override suspend fun getLineage(id: String): OperationLineage? = withContext(ioDispatcher) {
        val path = dao.getLineage(id, MAX_LINEAGE_DEPTH).map(OperationMapper::toDomain)
        val current = path.lastOrNull() ?: return@withContext null
        val children = dao.getChildren(current.id).map(OperationMapper::toDomain)
        val siblings = current.parentId?.let { parentId -> dao.getChildren(parentId).map(OperationMapper::toDomain) }.orEmpty()
        OperationLineage.of(path, children, siblings)
    }

    override suspend fun delete(id: String) = withContext(ioDispatcher) { dao.deleteById(id) }

    /** Banco e depois fita (spec 07, R3.3): se o banco falha, a fita fica como estava e o erro chega a quem chamou. */
    override suspend fun deleteAll() = withContext(ioDispatcher) {
        dao.deleteAll()
        sessionLog.clear()
    }

    companion object {
        /** Defesa contra ciclo na linhagem; cadeias reais são bem menores. */
        const val MAX_LINEAGE_DEPTH = 1000
    }
}
