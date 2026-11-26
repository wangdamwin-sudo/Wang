package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {
    @Query("SELECT * FROM generated_videos ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<GeneratedVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(video: GeneratedVideoEntity)

    @Query("DELETE FROM generated_videos WHERE id = :id")
    suspend fun deleteById(id: String)
}
