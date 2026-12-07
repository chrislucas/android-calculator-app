package com.br.persistentcalculator.core.operation.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OperationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: OperationEntity)

    @Query("SELECT * FROM operations ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<OperationEntity>>

    /** Mais recente primeiro, cada uma com o número de filhas diretas, numa consulta só (spec 08, R3.2). */
    @Query(
        """
        SELECT o.*, COUNT(c.id) AS child_count FROM operations o
        LEFT JOIN operations c ON c.parent_id = o.id
        GROUP BY o.id ORDER BY o.timestamp DESC
        """,
    )
    fun observeAllWithChildCount(): Flow<List<OperationWithChildCountRow>>

    @Query("SELECT * FROM operations WHERE id = :id")
    suspend fun getById(id: String): OperationEntity?

    @Query("SELECT * FROM operations WHERE id = :id")
    fun observeById(id: String): Flow<OperationEntity?>

    @Query("SELECT * FROM operations WHERE parent_id = :parentId ORDER BY timestamp ASC")
    suspend fun getChildren(parentId: String): List<OperationEntity>

    /** Da raiz até [id], subindo por `parent_id`. [maxDepth] protege contra ciclo (não deveria existir: o pai é sempre mais antigo). */
    @Query(
        """
        WITH RECURSIVE lineage(id, parent_id, timestamp, expression, postfix, result, angle_mode, depth) AS (
            SELECT id, parent_id, timestamp, expression, postfix, result, angle_mode, 0 FROM operations WHERE id = :id
            UNION ALL
            SELECT o.id, o.parent_id, o.timestamp, o.expression, o.postfix, o.result, o.angle_mode, l.depth + 1
            FROM operations o JOIN lineage l ON o.id = l.parent_id
            WHERE l.depth < :maxDepth
        )
        SELECT id, parent_id, timestamp, expression, postfix, result, angle_mode FROM lineage ORDER BY depth DESC
        """,
    )
    suspend fun getLineage(id: String, maxDepth: Int): List<OperationEntity>

    @Query("DELETE FROM operations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM operations")
    suspend fun deleteAll()
}
