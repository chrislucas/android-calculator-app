package com.br.persistentcalculator.core.operation.data.memory

import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.session.SessionOperationLog
import java.util.TreeMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Fita em memória (spec 06, R1.1, R1.2, R1.5). O [TreeMap] é a estrutura chave (timestamp) → valor ([Operation]) ordenada
 * que o requisito original pede; o [Mutex] serializa as escritas, e cada escrita publica uma cópia imutável no
 * [MutableStateFlow], de onde vêm as leituras (`observe`, `get`) sem trava.
 *
 * Escopo de processo: `single` no Koin.
 */
internal class InMemorySessionOperationLog : SessionOperationLog {
    private val mutex = Mutex()
    private val entries = TreeMap<Long, Operation>()
    private val snapshot = MutableStateFlow<List<Operation>>(emptyList())

    override suspend fun put(operation: Operation) {
        mutex.withLock {
            entries[operation.timestamp] = operation
            while (entries.size > MAX_ENTRIES) entries.pollFirstEntry()
            snapshot.value = entries.values.toList()
        }
    }

    override fun observe(): Flow<List<Operation>> = snapshot.asStateFlow()

    override fun get(timestamp: Long): Operation? = snapshot.value.firstOrNull { it.timestamp == timestamp }

    override suspend fun clear() {
        mutex.withLock {
            entries.clear()
            snapshot.value = emptyList()
        }
    }

    private companion object {
        const val MAX_ENTRIES = 200
    }
}
