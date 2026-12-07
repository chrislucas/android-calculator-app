package com.br.persistentcalculator.feature.graph.domain.repository

import com.br.persistentcalculator.feature.graph.domain.model.StoredGraphFunction
import java.io.IOException

/** Fake em memória: [stored] é o que está "no banco"; [replaceCalls] conta as gravações (para testar o adiamento). */
class FakeGraphFunctionRepository(initial: List<StoredGraphFunction> = emptyList()) : GraphFunctionRepository {
    var stored: List<StoredGraphFunction> = initial
        private set
    var replaceCalls = 0
        private set
    var clearCalls = 0
        private set
    var failReads = false
    var failWrites = false

    override suspend fun getAll(): List<StoredGraphFunction> {
        if (failReads) throw IOException("banco corrompido")
        return stored
    }

    override suspend fun replaceAll(functions: List<StoredGraphFunction>) {
        if (failWrites) throw IOException("disco cheio")
        replaceCalls++
        stored = functions
    }

    override suspend fun clear() {
        if (failWrites) throw IOException("disco cheio")
        clearCalls++
        stored = emptyList()
    }
}
