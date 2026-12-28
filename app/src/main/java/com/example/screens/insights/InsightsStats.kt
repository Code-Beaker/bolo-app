package com.example.screens.insights

import com.example.data.TranscriptionEntity
import com.example.models.TranscriptionSource
import java.util.Calendar
import java.util.Locale

data class DailyInsightPoint(
    val dayLabel: String,
    val dictations: Int,
    val words: Int,
    val durationSeconds: Int,
)

data class InsightsStats(
    val totalDictations: Int = 0,
    val totalWords: Int = 0,
    val totalDurationSeconds: Int = 0,
    val averageWordsPerDictation: Int = 0,
    val todayDictations: Int = 0,
    val todayWords: Int = 0,
    val streakDays: Int = 0,
    val overlayCount: Int = 0,
    val inAppCount: Int = 0,
    val dailyPoints: List<DailyInsightPoint> = emptyList(),
) {
    companion object {
        fun compute(
            entries: List<TranscriptionEntity>,
            nowMillis: Long = System.currentTimeMillis(),
        ): InsightsStats {
            if (entries.isEmpty()) {
                return InsightsStats(dailyPoints = emptyWeekPoints(nowMillis))
            }

            val totalDictations = entries.size
            val totalWords = entries.sumOf { it.wordCount }
            val totalDuration = entries.sumOf { it.durationSeconds }
            val avgWords = (totalWords.toFloat() / totalDictations).toInt()
            val overlayCount = entries.count { it.source == TranscriptionSource.OVERLAY.name }
            val inAppCount = entries.count { it.source == TranscriptionSource.IN_APP.name }

            val todayKey = dayKey(nowMillis)
            val byDay = entries.groupBy { dayKey(it.timestampMillis) }
            val todayEntries = byDay[todayKey].orEmpty()

            // Calculate consecutive day streak ending today (or yesterday if nothing yet today).
            var streak = 0
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            if (!byDay.containsKey(dayKey(cal.timeInMillis))) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            while (byDay.containsKey(dayKey(cal.timeInMillis))) {
                streak += 1
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }

            // Build chronological last-7-days series.
            val dailyPoints = (6 downTo 0).map { daysAgo ->
                val dayCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, -daysAgo)
                }
                val key = dayKey(dayCal.timeInMillis)
                val items = byDay[key].orEmpty()
                val label = dayCal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault())
                    ?.take(3)
                    ?: ""
                DailyInsightPoint(
                    dayLabel = label,
                    dictations = items.size,
                    words = items.sumOf { it.wordCount },
                    durationSeconds = items.sumOf { it.durationSeconds },
                )
            }

            return InsightsStats(
                totalDictations = totalDictations,
                totalWords = totalWords,
                totalDurationSeconds = totalDuration,
                averageWordsPerDictation = avgWords,
                todayDictations = todayEntries.size,
                todayWords = todayEntries.sumOf { it.wordCount },
                streakDays = streak,
                overlayCount = overlayCount,
                inAppCount = inAppCount,
                dailyPoints = dailyPoints,
            )
        }

        private fun emptyWeekPoints(nowMillis: Long): List<DailyInsightPoint> {
            return (6 downTo 0).map { daysAgo ->
                val dayCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, -daysAgo)
                }
                val label = dayCal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault())
                    ?.take(3)
                    ?: ""
                DailyInsightPoint(label, 0, 0, 0)
            }
        }

        private fun dayKey(millis: Long): Int {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }
    }
}
