package com.br.persistentcalculator.feature.calculator.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.feature.calculator.data.repository.DataStoreCalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.repository.CalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.viewmodel.CalculatorViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Calculadora: editor (puro), preferências (DataStore) e ViewModel. Registrado em `app.AppModules`. */
val calculatorModule = module {
    factory { ExpressionEditor() }
    single<CalculatorPreferencesRepository> {
        DataStoreCalculatorPreferencesRepository(dataStore = get(), ioDispatcher = get(named(DispatcherNames.IO)))
    }
    viewModel {
        CalculatorViewModel(
            savedStateHandle = get(),
            engine = get(),
            editor = get(),
            preferencesRepository = get(),
            operationRepository = get(),
            sessionLog = get(),
            defaultDispatcher = get(named(DispatcherNames.DEFAULT)),
        )
    }
}
