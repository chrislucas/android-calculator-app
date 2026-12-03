package com.br.persistentcalculator.app

import android.app.Application
import android.content.pm.ApplicationInfo
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

/** Inicia o Koin (DI do projeto; nunca Hilt) com [appModules]. */
class PersistentCalculatorApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        startKoin {
            androidLogger(if (debuggable) Level.ERROR else Level.NONE)
            androidContext(this@PersistentCalculatorApp)
            modules(appModules)
        }
    }
}
