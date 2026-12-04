package com.br.persistentcalculator.core.operation.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.core.common.MonotonicTimeProvider
import com.br.persistentcalculator.core.database.CalculatorDatabase
import com.br.persistentcalculator.core.operation.data.memory.InMemorySessionOperationLog
import com.br.persistentcalculator.core.operation.data.repository.RoomOperationRepository
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import com.br.persistentcalculator.core.operation.domain.session.SessionOperationLog
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Operações: DAO do banco único, fita da sessão e o repositório (dispatcher `IO`). Em `coreModules`: calculadora grava,
 * histórico lê. Fita e relógio monotônico são `single`: vivem o processo inteiro (spec 06, R1.2).
 */
val operationModule = module {
    single { get<CalculatorDatabase>().operationDao() }
    single { MonotonicTimeProvider(systemTimeProvider = get()) }
    single<SessionOperationLog> { InMemorySessionOperationLog() }
    single<OperationRepository> {
        RoomOperationRepository(
            dao = get(),
            sessionLog = get(),
            idProvider = get(),
            monotonicTime = get(),
            ioDispatcher = get(named(DispatcherNames.IO)),
        )
    }
}
