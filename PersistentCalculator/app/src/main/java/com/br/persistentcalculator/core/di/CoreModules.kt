package com.br.persistentcalculator.core.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.common.ScopeNames
import com.br.persistentcalculator.core.common.TimeProvider
import com.br.persistentcalculator.core.database.databaseModule
import com.br.persistentcalculator.core.datastore.dataStoreModule
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.operation.di.operationModule
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Dispatchers por nome: injete com `get(named(DispatcherNames.IO))`, nunca use `Dispatchers.*` direto. */
val dispatchersModule = module {
    single<CoroutineDispatcher>(named(DispatcherNames.MAIN)) { Dispatchers.Main.immediate }
    single<CoroutineDispatcher>(named(DispatcherNames.IO)) { Dispatchers.IO }
    single<CoroutineDispatcher>(named(DispatcherNames.DEFAULT)) { Dispatchers.Default }
}

/** Escopo do processo, no IO e com `SupervisorJob` (uma falha não cancela o resto). Injete com `get(named(ScopeNames.APPLICATION))`. */
val scopesModule = module {
    single<CoroutineScope>(named(ScopeNames.APPLICATION)) {
        CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>(named(DispatcherNames.IO)))
    }
}

/** Relógio do sistema, fuso do aparelho (`factory`: o usuário pode trocar o fuso com o app aberto) e ids UUID v4. */
val providersModule = module {
    single<TimeProvider> { TimeProvider(System::currentTimeMillis) }
    factory<ZoneId> { ZoneId.systemDefault() }
    single<IdProvider> { IdProvider { UUID.randomUUID().toString() } }
}

/** Motor de expressões (sem estado). `core.expression` não importa Koin: a ligação fica aqui. */
val expressionModule = module {
    single { ExpressionEngine() }
}

val coreModules: List<Module> = listOf(
    dispatchersModule,
    scopesModule,
    providersModule,
    expressionModule,
    dataStoreModule,
    databaseModule,
    operationModule,
)
