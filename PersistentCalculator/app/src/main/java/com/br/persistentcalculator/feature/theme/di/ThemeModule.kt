package com.br.persistentcalculator.feature.theme.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.feature.theme.data.repository.DataStoreThemePreferencesRepository
import com.br.persistentcalculator.feature.theme.domain.repository.ThemePreferencesRepository
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Tema claro/escuro (spec 13): preferência no DataStore. Registrado em `app.AppModules`. */
val themeModule = module {
    single<ThemePreferencesRepository> {
        DataStoreThemePreferencesRepository(dataStore = get(), ioDispatcher = get(named(DispatcherNames.IO)))
    }
}
