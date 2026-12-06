package com.br.persistentcalculator.feature.graph.di

import androidx.room.Room
import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.feature.graph.data.local.GraphDatabase
import com.br.persistentcalculator.feature.graph.data.repository.DataStoreGraphPreferencesRepository
import com.br.persistentcalculator.feature.graph.data.repository.RoomGraphFunctionRepository
import com.br.persistentcalculator.feature.graph.domain.analysis.ExtremaFinder
import com.br.persistentcalculator.feature.graph.domain.analysis.FunctionAnalyzer
import com.br.persistentcalculator.feature.graph.domain.analysis.IntersectionFinder
import com.br.persistentcalculator.feature.graph.domain.analysis.RootFinder
import com.br.persistentcalculator.feature.graph.domain.analysis.ValueTableBuilder
import com.br.persistentcalculator.feature.graph.domain.repository.GraphFunctionRepository
import com.br.persistentcalculator.feature.graph.domain.repository.GraphPreferencesRepository
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Dados e análise do gráfico (spec 12): o banco da feature (`graph.db`, um por processo), os repositórios e as classes de
 * domínio da análise e da tabela. Registrado em `app.AppModules`. Testes trocam o banco por um em memória sobrescrevendo o
 * `single`.
 */
val graphDataModule = module {
    single { Room.databaseBuilder(androidContext(), GraphDatabase::class.java, GraphDatabase.NAME).build() }
    single { get<GraphDatabase>().graphFunctionDao() }
    single<GraphFunctionRepository> { RoomGraphFunctionRepository(dao = get(), ioDispatcher = get(named(DispatcherNames.IO))) }
    single<GraphPreferencesRepository> {
        DataStoreGraphPreferencesRepository(dataStore = get(), ioDispatcher = get(named(DispatcherNames.IO)))
    }
    factory { RootFinder() }
    factory { ExtremaFinder() }
    factory { IntersectionFinder(rootFinder = get()) }
    factory { FunctionAnalyzer(rootFinder = get(), extremaFinder = get(), intersectionFinder = get()) }
    factory { ValueTableBuilder() }
}
