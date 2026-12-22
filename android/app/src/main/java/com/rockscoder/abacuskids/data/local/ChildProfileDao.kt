package com.rockscoder.abacuskids.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ChildProfileDao {
    @Query("SELECT * FROM child_profiles ORDER BY rowid ASC")
    fun observeAll(): Flow<List<ChildProfileEntity>>

    @Query("SELECT * FROM child_profiles ORDER BY rowid ASC")
    suspend fun getAll(): List<ChildProfileEntity>

    @Query("SELECT * FROM child_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ChildProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ChildProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ChildProfileEntity>)

    @Query("DELETE FROM child_profiles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM child_profiles")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<ChildProfileEntity>) {
        deleteAll()
        upsertAll(entities)
    }

    @Query("SELECT COUNT(*) FROM child_profiles")
    suspend fun count(): Int
}
