package com.example.data

import kotlinx.coroutines.flow.Flow

class DictionaryRepository(private val dao: DictionaryDao) {
    val allWords: Flow<List<DictionaryWordEntity>> = dao.observeAll()

    suspend fun addWord(term: String, spokenAs: String): Long {
        return dao.insert(
            DictionaryWordEntity(
                term = term.trim(),
                spokenAs = spokenAs.trim(),
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun updateWord(entry: DictionaryWordEntity, term: String, spokenAs: String) {
        dao.update(
            entry.copy(
                term = term.trim(),
                spokenAs = spokenAs.trim(),
            ),
        )
    }

    suspend fun restore(entry: DictionaryWordEntity) {
        dao.insert(entry)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun seedIfEmpty() {
        if (dao.count() > 0) return
        val starter = listOf(
            "daylog" to "day log",
            "faster-whisper" to "fast whisper",
            "Antigravity" to "anti gravity",
        )
        starter.forEach { (term, spokenAs) ->
            dao.insert(
                DictionaryWordEntity(
                    term = term,
                    spokenAs = spokenAs,
                    createdAtMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    companion object {
        /**
         * Applies case-insensitive whole-word replacement rules after transcription,
         * matching the desktop Dictionary specification.
         */
        fun applyReplacements(text: String, rules: List<DictionaryWordEntity>): String {
            var output = text
            rules.filter { it.spokenAs.isNotBlank() && it.term.isNotBlank() }
                .forEach { rule ->
                    val pattern = Regex(
                        "\\b${Regex.escape(rule.spokenAs.trim())}\\b",
                        RegexOption.IGNORE_CASE,
                    )
                    output = output.replace(pattern, rule.term.trim())
                }
            return output
        }
    }
}
