package com.example.data.model

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object PixgramDateUtils {
    private val FULL_DATE_PATTERN = "MMM d, yyyy"
    private val SHORT_DATE_PATTERN = "MMM d"

    fun resolveMillisFromRelativeLabel(
        relativeLabel: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val clean = relativeLabel.trim().lowercase(Locale.US)
        if (clean.isEmpty() || clean == "just now" || clean == "today") {
            return nowMillis
        }
        Regex("^(\\d+)\\s*m$").matchEntire(clean)?.let { match ->
            val mins = match.groupValues[1].toLongOrNull() ?: 0L
            return nowMillis - TimeUnit.MINUTES.toMillis(mins)
        }
        Regex("^(\\d+)\\s*h$").matchEntire(clean)?.let { match ->
            val hours = match.groupValues[1].toLongOrNull() ?: 0L
            return nowMillis - TimeUnit.HOURS.toMillis(hours)
        }
        Regex("^(\\d+)\\s*d$").matchEntire(clean)?.let { match ->
            val days = match.groupValues[1].toLongOrNull() ?: 0L
            return nowMillis - TimeUnit.DAYS.toMillis(days)
        }
        Regex("(\\d+)\\s*month").find(clean)?.let { match ->
            val months = match.groupValues[1].toIntOrNull() ?: 1
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.MONTH, -months.coerceAtLeast(1))
            }
            return cal.timeInMillis
        }
        Regex("(\\d+)\\s*week").find(clean)?.let { match ->
            val weeks = match.groupValues[1].toLongOrNull() ?: 1L
            return nowMillis - TimeUnit.DAYS.toMillis(weeks * 7L)
        }
        return nowMillis
    }

    fun formatExplicitDate(
        timestamp: Timestamp?,
        relativeFallback: String = "",
        nowMillis: Long = System.currentTimeMillis(),
        prefix: String = "Date: "
    ): String {
        val millis = timestamp?.toDate()?.time
            ?: resolveMillisFromRelativeLabel(relativeFallback, nowMillis)
        val formatted = SimpleDateFormat(FULL_DATE_PATTERN, Locale.US).format(Date(millis))
        return "$prefix$formatted"
    }

    fun formatShortDateBadge(
        timestamp: Timestamp?,
        relativeFallback: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val millis = timestamp?.toDate()?.time
            ?: resolveMillisFromRelativeLabel(relativeFallback, nowMillis)
        return SimpleDateFormat(SHORT_DATE_PATTERN, Locale.US).format(Date(millis))
    }

    fun isLocalOnlyStorySlideId(slideId: String): Boolean {
        val trimmed = slideId.trim()
        if (trimmed.isEmpty()) return true
        return trimmed.startsWith("starter_") ||
            trimmed.startsWith("archive_") ||
            trimmed.startsWith("arch_slide_") ||
            trimmed.startsWith("sl_") ||
            trimmed.startsWith("hl_cover_") ||
            trimmed.endsWith("_cover")
    }
}
