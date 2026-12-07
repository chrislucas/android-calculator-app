package com.br.persistentcalculator.feature.history.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.core.common.ScopeNames
import com.br.persistentcalculator.feature.history.presentation.lineage.LineageViewModel
import com.br.persistentcalculator.feature.history.presentation.mapper.HistorySectionMapper
import com.br.persistentcalculator.feature.history.presentation.viewmodel.HistoryViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Histórico (spec 07): ViewModel com o `OperationRepository` direto (sem UseCase) e o mapper de dias no fuso do aparelho. */
val historyModule = module {
    factory { HistorySectionMapper(zoneId = get(), timeProvider = get()) }
    viewModel {
        HistoryViewModel(
            operationRepository = get(),
            sectionMapper = get(),
            applicationScope = get(named(ScopeNames.APPLICATION)),
            defaultDispatcher = get(named(DispatcherNames.DEFAULT)),
        )
    }
    viewModel {
        LineageViewModel(
            savedStateHandle = get(),
            operationRepository = get(),
            defaultDispatcher = get(named(DispatcherNames.DEFAULT)),
        )
    }
}
