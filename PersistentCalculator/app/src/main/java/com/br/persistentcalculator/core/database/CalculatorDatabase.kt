package com.br.persistentcalculator.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.br.persistentcalculator.core.operation.data.local.OperationDao
import com.br.persistentcalculator.core.operation.data.local.OperationEntity

/**
 * Banco local do app (`persistent_calculator.db`). Schema exportado em `app/schemas/`: mudança de versão exige migração
 * escrita e testada, nunca `fallbackToDestructiveMigration` (o histórico do usuário é o produto).
 */
@Database(entities = [OperationEntity::class], version = 1, exportSchema = true)
abstract class CalculatorDatabase : RoomDatabase() {
    abstract fun operationDao(): OperationDao

    companion object {
        const val NAME = "persistent_calculator.db"
    }
}
