package com.br.persistentcalculator.core.operation.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.core.database.CalculatorDatabase
import com.br.persistentcalculator.core.operation.data.repository.RoomOperationRepository
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Operações: DAO do banco único e o repositório (dispatcher `IO`). Em `coreModules`: calculadora grava, histórico lê. */
val operationModule = module {
    single { get<CalculatorDatabase>().operationDao() }
    single<OperationRepository> {
        RoomOperationRepository(dao = get(), idProvider = get(), timeProvider = get(), ioDispatcher = get(named(DispatcherNames.IO)))
    }
}
