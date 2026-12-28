package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.models.TranscriptionSource

@Entity(tableName = "transcription_entries")
data class TranscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val timestampMillis: Long,
    val durationSeconds: Int,
    val wordCount: Int,
    val languageCode: String,
    val source: String,
) {
    val parsedSource: TranscriptionSource
        get() = TranscriptionSource.entries.firstOrNull { it.name == source }
            ?: TranscriptionSource.IN_APP
}
