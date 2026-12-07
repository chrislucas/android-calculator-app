package com.br.persistentcalculator.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Um só `DataStore<Preferences>` por arquivo (exigência do DataStore): `single`. */
val dataStoreModule = module {
    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.create { androidContext().preferencesDataStoreFile(DataStoreFiles.SETTINGS) }
    }
}
