package com.br.persistentcalculator.app

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin

/**
 * Application dos testes Robolectric (ver `robolectric.properties`).
 *
 * O Robolectric cria uma Application nova por teste, mas o `GlobalContext` do Koin é estático: sem o
 * `stopKoin()`, o segundo teste lança `KoinApplicationAlreadyStartedException`, e `single`s com Context
 * (Room, DataStore) apontariam para o Context do teste anterior.
 */
class TestPersistentCalculatorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        stopKoin()
        startKoin {
            androidContext(this@TestPersistentCalculatorApp)
            modules(appModules)
        }
    }
}
