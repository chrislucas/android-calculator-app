package com.br.persistentcalculator.core.operation.domain.repository

import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.Operation
import kotlinx.coroutines.flow.Flow

/**
 * Operações gravadas. A calculadora grava; histórico e cadeias leem. Os ViewModels usam esta interface direto (sem UseCase).
 */
interface OperationRepository {
    /** Atribui `id` e `timestamp`, grava e devolve a operação completa. Falha de gravação propaga. */
    suspend fun record(newOperation: NewOperation): Operation

    /** Mais recente primeiro; reemite a cada mudança. */
    fun observeAll(): Flow<List<Operation>>

    suspend fun getById(id: String): Operation?

    fun observeById(id: String): Flow<Operation?>

    /** Filhas diretas, da mais antiga para a mais nova. */
    suspend fun getChildren(id: String): List<Operation>

    /** Da raiz até a operação [id] (inclusive). Vazia se [id] não existir. */
    suspend fun getLineage(id: String): List<Operation>

    /** Apaga uma operação; as filhas viram raízes (`parentId = null`). */
    suspend fun delete(id: String)

    /** Apaga todas as operações do banco **e** da fita da sessão (spec 06). Falha do banco propaga e não toca na fita. */
    suspend fun deleteAll()
}
