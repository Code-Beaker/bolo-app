package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeFormatter {
    private val timeFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("h:mm a", Locale.getDefault())
    }

    private val dateTimeFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
    }

    private val calendarHolder = object : ThreadLocal<Pair<Calendar, Calendar>>() {
        override fun initialValue(): Pair<Calendar, Calendar> =
            Calendar.getInstance() to Calendar.getInstance()
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatTimestamp(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val (now, target) = calendarHolder.get() ?: (Calendar.getInstance() to Calendar.getInstance())
        now.timeInMillis = nowMillis
        target.timeInMillis = timestampMillis
        val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
        val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)
        val date = Date(timestampMillis)
        return when {
            sameYear && dayDiff == 0 ->
                "Today · ${timeFormatter.get()?.format(date).orEmpty()}"
            sameYear && dayDiff == 1 ->
                "Yesterday · ${timeFormatter.get()?.format(date).orEmpty()}"
            else ->
                dateTimeFormatter.get()?.format(date).orEmpty()
        }
    }

    fun countWords(text: String): Int {
        var count = 0
        var inWord = false
        for (i in text.indices) {
            if (text[i].isWhitespace()) {
                inWord = false
            } else if (!inWord) {
                inWord = true
                count++
            }
        }
        return count
    }
}
