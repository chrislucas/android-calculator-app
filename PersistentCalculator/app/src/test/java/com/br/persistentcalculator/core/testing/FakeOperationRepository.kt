package com.br.persistentcalculator.core.testing

import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.common.TimeProvider
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.model.OperationLineage
import com.br.persistentcalculator.core.operation.domain.model.OperationWithChildCount
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Operações em memória, com as mesmas regras do repositório Room: id e timestamp dos providers, mais recente primeiro,
 * filhas viram raízes quando o pai é apagado. Com [failOnRecord], `record` lança `IOException` (disco cheio); com
 * [failOnDelete]/[failOnDeleteAll], as exclusões lançam sem apagar nada. [deletedIds] e [deleteAllCount] contam as chamadas
 * que deram certo (o histórico confere que desfazer não toca no banco).
 */
class FakeOperationRepository(
    private val idProvider: IdProvider = FakeIdProvider(),
    private val timeProvider: TimeProvider = FakeTimeProvider(),
) : OperationRepository {
    private val operations = MutableStateFlow<List<Operation>>(emptyList())

    var failOnRecord = false
    var failOnDelete = false
    var failOnDeleteAll = false

    private val _deletedIds = mutableListOf<String>()
    val deletedIds: List<String> get() = _deletedIds
    var deleteAllCount = 0
        private set

    /** Tudo o que está gravado, na ordem de gravação. */
    val recorded: List<Operation> get() = operations.value

    override suspend fun record(newOperation: NewOperation): Operation {
        if (failOnRecord) throw IOException("falha simulada ao gravar")
        val parentId = newOperation.parentId?.takeIf { id -> operations.value.any { it.id == id } }
        val operation = newOperation.copy(parentId = parentId).toOperation(idProvider.newId(), timeProvider.nowMillis())
        operations.update { it + operation }
        return operation
    }

    override fun observeAll(): Flow<List<Operation>> = operations.map { it.newestFirst() }

    override suspend fun getById(id: String): Operation? = operations.value.firstOrNull { it.id == id }

    override fun observeById(id: String): Flow<Operation?> = operations.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getChildren(id: String): List<Operation> = operations.value.filter { it.parentId == id }.sortedBy { it.timestamp }

    override suspend fun getLineage(id: String): OperationLineage? {
        val path = generateSequence(operations.value.firstOrNull { it.id == id }) { current ->
            operations.value.firstOrNull { it.id == current.parentId }
        }.toList().reversed()
        val current = path.lastOrNull() ?: return null
        return OperationLineage.of(path, getChildren(current.id), current.parentId?.let { getChildren(it) }.orEmpty())
    }

    override fun observeAllWithChildCount(): Flow<List<OperationWithChildCount>> = operations.map { list ->
        list.newestFirst().map { operation -> OperationWithChildCount(operation, list.count { it.parentId == operation.id }) }
    }

    override suspend fun delete(id: String) {
        if (failOnDelete) throw IOException("falha simulada ao apagar")
        _deletedIds += id
        operations.update { list -> list.filterNot { it.id == id }.map { if (it.parentId == id) it.copy(parentId = null) else it } }
    }

    override suspend fun deleteAll() {
        if (failOnDeleteAll) throw IOException("falha simulada ao limpar")
        deleteAllCount++
        operations.value = emptyList()
    }

    // Empate de timestamp (relógio parado no teste): a gravada por último aparece primeiro.
    private fun List<Operation>.newestFirst(): List<Operation> = asReversed().sortedByDescending { it.timestamp }
}
