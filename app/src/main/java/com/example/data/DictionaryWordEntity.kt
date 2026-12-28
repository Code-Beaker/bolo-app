package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dictionary_words")
data class DictionaryWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val term: String,
    val spokenAs: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)
