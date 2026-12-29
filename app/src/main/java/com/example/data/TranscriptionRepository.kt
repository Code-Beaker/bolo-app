package com.example.data

import com.example.models.DictationDraft
import com.example.models.TranscriptionSource
import com.example.utils.TimeFormatter
import kotlinx.coroutines.flow.Flow

class TranscriptionRepository(private val dao: TranscriptionDao) {
    val allEntries: Flow<List<TranscriptionEntity>> = dao.observeAll()

    fun recentEntries(limit: Int = 3): Flow<List<TranscriptionEntity>> = dao.observeRecent(limit)

    suspend fun saveDraft(draft: DictationDraft): Long {
        return dao.insert(
            TranscriptionEntity(
                text = draft.text,
                timestampMillis = System.currentTimeMillis(),
                durationSeconds = draft.durationSeconds,
                wordCount = draft.wordCount,
                languageCode = draft.languageCode,
                source = draft.source.name,
            ),
        )
    }

    suspend fun restore(entry: TranscriptionEntity) {
        dao.insert(entry)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun deleteAll() {
        dao.deleteAll()
    }

    suspend fun seedIfEmpty() {
        if (dao.count() > 0) return
        val now = System.currentTimeMillis()
        val minute = 60_000L
        val hour = 60 * minute
        val samples = listOf(
            Triple(
                "Hey Alex, just finished reviewing the Android overlay build. The pill expansion feels super crisp and the waveform timing hits right on beat—ready to demo on Thursday.",
                now - 18 * minute,
                14 to TranscriptionSource.OVERLAY,
            ),
            Triple(
                "Weekly product notes: streamline onboarding permissions, keep the clipboard insertion banner crystal clear, and ship the dark-first polish before Friday's internal test.",
                now - 2 * hour,
                19 to TranscriptionSource.IN_APP,
            ),
            Triple(
                "Quick reply to Sarah: happy to swap the 3 PM slot to 4:15 PM so we can include design review and finalize the mobile typography specs.",
                now - 6 * hour,
                11 to TranscriptionSource.OVERLAY,
            ),
            Triple(
                "Grocery run after work: espresso beans, sparkling water, Greek yogurt, blueberries, and sourdough bread from the corner bakery.",
                now - 22 * hour,
                9 to TranscriptionSource.SAMPLE,
            ),
            Triple(
                "Architecture checklist: keep TranscriptionEngine behind an interface so a local Whisper runtime can plug straight into both the floating service and the in-app mic sheet.",
                now - 28 * hour,
                16 to TranscriptionSource.SAMPLE,
            ),
            Triple(
                "Thank you everyone for joining the sprint kickoff. I will post the finalized milestones and owner assignments in the engineering channel right after lunch.",
                now - 50 * hour,
                13 to TranscriptionSource.SAMPLE,
            ),
        )
        samples.forEach { (text, timestamp, meta) ->
            dao.insert(
                TranscriptionEntity(
                    text = text,
                    timestampMillis = timestamp,
                    durationSeconds = meta.first,
                    wordCount = TimeFormatter.countWords(text),
                    languageCode = "en-US",
                    source = meta.second.name,
                ),
            )
        }
    }
}
