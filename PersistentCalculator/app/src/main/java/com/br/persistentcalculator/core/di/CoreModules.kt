package com.br.persistentcalculator.core.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.common.TimeProvider
import com.br.persistentcalculator.core.database.databaseModule
import com.br.persistentcalculator.core.datastore.dataStoreModule
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.operation.di.operationModule
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Dispatchers por nome: injete com `get(named(DispatcherNames.IO))`, nunca use `Dispatchers.*` direto. */
val dispatchersModule = module {
    single<CoroutineDispatcher>(named(DispatcherNames.MAIN)) { Dispatchers.Main.immediate }
    single<CoroutineDispatcher>(named(DispatcherNames.IO)) { Dispatchers.IO }
    single<CoroutineDispatcher>(named(DispatcherNames.DEFAULT)) { Dispatchers.Default }
}

/** Relógio do sistema e ids UUID v4. */
val providersModule = module {
    single<TimeProvider> { TimeProvider(System::currentTimeMillis) }
    single<IdProvider> { IdProvider { UUID.randomUUID().toString() } }
}

/** Motor de expressões (sem estado). `core.expression` não importa Koin: a ligação fica aqui. */
val expressionModule = module {
    single { ExpressionEngine() }
}

val coreModules: List<Module> = listOf(
    dispatchersModule,
    providersModule,
    expressionModule,
    dataStoreModule,
    databaseModule,
    operationModule,
)
