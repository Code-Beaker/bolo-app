package com.example.screens.insights

import androidx.compose.runtime.Immutable
import com.example.data.TranscriptionEntity
import com.example.models.TranscriptionSource
import java.util.Calendar
import java.util.Locale

@Immutable
data class DailyInsightPoint(
    val dayLabel: String,
    val dictations: Int,
    val words: Int,
    val durationSeconds: Int,
)

@Immutable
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
            val cal = Calendar.getInstance()
            val locale = Locale.getDefault()
            if (entries.isEmpty()) {
                return InsightsStats(dailyPoints = emptyWeekPoints(nowMillis, cal, locale))
            }

            val totalDictations = entries.size
            var totalWords = 0
            var totalDuration = 0
            var overlayCount = 0
            var inAppCount = 0
            val byDay = HashMap<Int, MutableList<TranscriptionEntity>>()

            for (entry in entries) {
                totalWords += entry.wordCount
                totalDuration += entry.durationSeconds
                when (entry.source) {
                    TranscriptionSource.OVERLAY.name -> overlayCount += 1
                    TranscriptionSource.IN_APP.name -> inAppCount += 1
                }
                val key = dayKey(entry.timestampMillis, cal)
                byDay.getOrPut(key) { ArrayList() }.add(entry)
            }

            val avgWords = (totalWords.toFloat() / totalDictations).toInt()
            val todayKey = dayKey(nowMillis, cal)
            val todayEntries = byDay[todayKey].orEmpty()

            // Calculate consecutive day streak ending today (or yesterday if nothing yet today).
            var streak = 0
            cal.timeInMillis = nowMillis
            if (!byDay.containsKey(dayKey(cal))) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            while (byDay.containsKey(dayKey(cal))) {
                streak += 1
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }

            // Build chronological last-7-days series.
            val dailyPoints = (6 downTo 0).map { daysAgo ->
                cal.timeInMillis = nowMillis
                cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
                val key = dayKey(cal)
                val items = byDay[key]
                val label = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, locale)
                    ?.take(3)
                    ?: ""
                var dayWords = 0
                var dayDuration = 0
                if (items != null) {
                    for (item in items) {
                        dayWords += item.wordCount
                        dayDuration += item.durationSeconds
                    }
                }
                DailyInsightPoint(
                    dayLabel = label,
                    dictations = items?.size ?: 0,
                    words = dayWords,
                    durationSeconds = dayDuration,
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

        private fun emptyWeekPoints(
            nowMillis: Long,
            cal: Calendar,
            locale: Locale,
        ): List<DailyInsightPoint> {
            return (6 downTo 0).map { daysAgo ->
                cal.timeInMillis = nowMillis
                cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
                val label = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, locale)
                    ?.take(3)
                    ?: ""
                DailyInsightPoint(label, 0, 0, 0)
            }
        }

        private fun dayKey(millis: Long, cal: Calendar): Int {
            cal.timeInMillis = millis
            return dayKey(cal)
        }

        private fun dayKey(cal: Calendar): Int {
            return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }
    }
}
