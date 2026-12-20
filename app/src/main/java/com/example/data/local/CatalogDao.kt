package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_components ORDER BY family ASC, is_custom DESC, name ASC")
    fun observeAll(): Flow<List<CatalogComponentEntity>>

    @Query("SELECT * FROM catalog_components ORDER BY family ASC, name ASC")
    suspend fun getAllOnce(): List<CatalogComponentEntity>

    @Query("SELECT * FROM catalog_components WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<CatalogComponentEntity?>

    @Query("SELECT * FROM catalog_components WHERE id = :id LIMIT 1")
    suspend fun getByIdOnce(id: String): CatalogComponentEntity?

    @Query("SELECT COUNT(*) FROM catalog_components")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CatalogComponentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CatalogComponentEntity>)

    @Query("DELETE FROM catalog_components WHERE id = :id")
    suspend fun deleteById(id: String)
}
