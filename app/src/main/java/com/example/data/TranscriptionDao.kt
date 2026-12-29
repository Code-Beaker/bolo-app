package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptionDao {
    @Query("SELECT * FROM transcription_entries ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<TranscriptionEntity>>

    @Query("SELECT * FROM transcription_entries ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TranscriptionEntity>>

    @Query("SELECT COUNT(*) FROM transcription_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TranscriptionEntity): Long

    @Query("DELETE FROM transcription_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transcription_entries")
    suspend fun deleteAll()
}
