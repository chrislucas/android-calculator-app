package com.br.persistentcalculator.core.database

import androidx.room.Room
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Um banco por processo (`single`). Testes trocam por um banco em memória sobrescrevendo este `single`. */
val databaseModule = module {
    single { Room.databaseBuilder(androidContext(), CalculatorDatabase::class.java, CalculatorDatabase.NAME).build() }
}
