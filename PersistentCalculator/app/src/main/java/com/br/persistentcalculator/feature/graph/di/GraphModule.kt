package com.br.persistentcalculator.feature.graph.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import com.br.persistentcalculator.feature.graph.domain.sampling.DiscontinuityDetector
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import com.br.persistentcalculator.feature.graph.presentation.viewmodel.GraphViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Gráficos: leitura das funções e amostragem (domínio puro da spec 10) e o ViewModel, que usa também o [graphDataModule]
 * (spec 12). Registrado em `app.AppModules`.
 */
val graphModule = module {
    factory { FunctionDefinitionParser(engine = get()) }
    factory { DiscontinuityDetector() }
    factory { FunctionSampler(discontinuityDetector = get()) }
    viewModel {
        GraphViewModel(
            savedStateHandle = get(),
            parser = get(),
            sampler = get(),
            analyzer = get(),
            tableBuilder = get(),
            functionRepository = get(),
            preferencesRepository = get(),
            idProvider = get(),
            defaultDispatcher = get(named(DispatcherNames.DEFAULT)),
            mainDispatcher = get(named(DispatcherNames.MAIN)),
        )
    }
}
