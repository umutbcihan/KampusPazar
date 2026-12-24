package com.kampuspazar.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

val TURKISH: Locale = Locale.forLanguageTag("tr-TR")

fun formatPrice(price: Long): String =
    if (price == 0L) "Ücretsiz" else NumberFormat.getIntegerInstance(TURKISH).format(price) + " ₺"

fun formatRelative(date: Date?, now: Long = System.currentTimeMillis()): String {
    if (date == null) return "şimdi"
    val diff = (now - date.time).coerceAtLeast(0)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    return when {
        minutes < 1 -> "az önce"
        minutes < 60 -> "$minutes dk önce"
        minutes < 60 * 24 -> "${minutes / 60} sa önce"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)} gün önce"
        else -> SimpleDateFormat("d MMM", TURKISH).format(date)
    }
}

/** Bugünün mesajları için "14:05", önceki günler için "4 Ara 14:05". */
fun formatClock(date: Date?, now: Long = System.currentTimeMillis()): String {
    if (date == null) return ""
    val day = SimpleDateFormat("yyyyMMdd", TURKISH)
    val pattern = if (day.format(date) == day.format(Date(now))) "HH:mm" else "d MMM HH:mm"
    return SimpleDateFormat(pattern, TURKISH).format(date)
}

/** Türkçe büyük/küçük harf duyarsız arama için. */
fun String.searchKey(): String = lowercase(TURKISH).trim()

fun initialsOf(name: String): String =
    name.split(' ').filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "?" }
