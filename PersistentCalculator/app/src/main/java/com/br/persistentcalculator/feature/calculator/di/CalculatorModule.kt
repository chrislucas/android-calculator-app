package com.br.persistentcalculator.feature.calculator.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.presentation.viewmodel.CalculatorViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Calculadora: editor (puro) e ViewModel com o motor no dispatcher `DEFAULT`. Registrado em `app.AppModules`. */
val calculatorModule = module {
    factory { ExpressionEditor() }
    viewModel {
        CalculatorViewModel(
            savedStateHandle = get(),
            engine = get(),
            editor = get(),
            defaultDispatcher = get(named(DispatcherNames.DEFAULT)),
        )
    }
}
