package com.br.persistentcalculator.core.operation.domain.session

import com.br.persistentcalculator.core.operation.domain.model.Operation
import kotlinx.coroutines.flow.Flow

/**
 * Fita da sessão (spec 06, R1): as operações gravadas neste processo, em memória, numa estrutura ordenada
 * **chave → valor** com chave = `timestamp`. Não sobrevive à morte do processo (é a sessão); o banco continua sendo a fonte
 * de verdade do histórico. Quem escreve é o `OperationRepository.record`, depois do banco.
 */
interface SessionOperationLog {
    /** Acrescenta ou substitui a operação da chave `operation.timestamp`; acima do limite, sai a mais antiga. */
    suspend fun put(operation: Operation)

    /** Fotografia em ordem crescente de timestamp, reemitida a cada mudança. */
    fun observe(): Flow<List<Operation>>

    fun get(timestamp: Long): Operation?

    suspend fun clear()
}
