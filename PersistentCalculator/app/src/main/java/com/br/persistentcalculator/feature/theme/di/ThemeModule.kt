package com.br.persistentcalculator.feature.theme.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.feature.theme.data.repository.DataStoreThemePreferencesRepository
import com.br.persistentcalculator.feature.theme.domain.repository.ThemePreferencesRepository
import com.br.persistentcalculator.feature.theme.presentation.viewmodel.ThemeViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Tema claro/escuro (spec 13): preferência no DataStore e ViewModel da raiz do app. Registrado em `app.AppModules`. */
val themeModule = module {
    single<ThemePreferencesRepository> {
        DataStoreThemePreferencesRepository(dataStore = get(), ioDispatcher = get(named(DispatcherNames.IO)))
    }
    viewModel { ThemeViewModel(savedStateHandle = get(), repository = get()) }
}
