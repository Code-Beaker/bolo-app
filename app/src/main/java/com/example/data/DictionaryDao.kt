package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DictionaryDao {
    @Query("SELECT * FROM dictionary_words ORDER BY LOWER(term) ASC")
    fun observeAll(): Flow<List<DictionaryWordEntity>>

    @Query("SELECT COUNT(*) FROM dictionary_words")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DictionaryWordEntity): Long

    @Update
    suspend fun update(entry: DictionaryWordEntity)

    @Query("DELETE FROM dictionary_words WHERE id = :id")
    suspend fun deleteById(id: Long)
}
