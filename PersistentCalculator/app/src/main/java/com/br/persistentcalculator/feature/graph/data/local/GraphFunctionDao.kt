package com.br.persistentcalculator.feature.graph.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface GraphFunctionDao {
    @Query("SELECT * FROM graph_functions ORDER BY position")
    suspend fun getAll(): List<GraphFunctionEntity>

    /** Apaga e insere na mesma transação. */
    @Transaction
    suspend fun replaceAll(entities: List<GraphFunctionEntity>) {
        deleteAll()
        insertAll(entities)
    }

    @Insert
    suspend fun insertAll(entities: List<GraphFunctionEntity>)

    @Query("DELETE FROM graph_functions")
    suspend fun deleteAll()
}
