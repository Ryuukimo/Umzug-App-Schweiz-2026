package com.ryuukimo.swipeclean.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1000 && unit < units.lastIndex) {
        value /= 1000
        unit++
    }
    return if (unit == 0) "${bytes} B"
    else String.format(Locale.GERMAN, "%.1f %s", value, units[unit])
}

fun formatDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.GERMAN).format(Date(millis))

fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.GERMAN, "%d:%02d", minutes, seconds)
}
