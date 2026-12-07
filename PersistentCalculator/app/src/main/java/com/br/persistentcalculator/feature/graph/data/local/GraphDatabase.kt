package com.br.persistentcalculator.feature.graph.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Banco da feature de gráficos (`graph.db`, spec 12 D1), separado do `CalculatorDatabase`: o `core` não importa a feature,
 * e a feature fica extraível para um módulo próprio sem migração no banco das operações. Schema exportado em `app/schemas/`;
 * mudança de versão exige migração escrita e testada.
 */
@Database(entities = [GraphFunctionEntity::class], version = 1, exportSchema = true)
abstract class GraphDatabase : RoomDatabase() {
    abstract fun graphFunctionDao(): GraphFunctionDao

    companion object {
        const val NAME = "graph.db"
    }
}
