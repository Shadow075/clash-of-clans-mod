package com.coctimers.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeFormatters {

    fun formatCountdown(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "Готово"
        val totalSeconds = remainingMillis / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return buildString {
            if (days > 0) append("${days}д ")
            if (days > 0 || hours > 0) append("${hours.toString().padStart(2, '0')}ч ")
            append("${minutes.toString().padStart(2, '0')}м ")
            append("${seconds.toString().padStart(2, '0')}с")
        }.trim()
    }

    fun formatCompactCountdown(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "Готово"
        val totalMinutes = remainingMillis / 60_000L
        val days = totalMinutes / 1440L
        val hours = (totalMinutes % 1440L) / 60L
        val minutes = totalMinutes % 60L
        return when {
            days > 0 -> "${days}д ${hours}ч"
            hours > 0 -> "${hours}ч ${minutes}м"
            else -> "${minutes.coerceAtLeast(1)}м"
        }
    }

    fun formatCompletionTime(endTimestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val locale = Locale("ru", "RU")
        val timeFormat = SimpleDateFormat("HH:mm", locale)
        val dateFormat = SimpleDateFormat("d MMM, HH:mm", locale)

        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val endCal = Calendar.getInstance().apply { timeInMillis = endTimestampMillis }

        val sameYear = nowCal.get(Calendar.YEAR) == endCal.get(Calendar.YEAR)
        val dayDiff = endCal.get(Calendar.DAY_OF_YEAR) - nowCal.get(Calendar.DAY_OF_YEAR)

        return when {
            sameYear && dayDiff == 0 -> "Сегодня, ${timeFormat.format(Date(endTimestampMillis))}"
            sameYear && dayDiff == 1 -> "Завтра, ${timeFormat.format(Date(endTimestampMillis))}"
            else -> dateFormat.format(Date(endTimestampMillis))
        }
    }
}
