package com.example.core

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val ptBrLocale = Locale.Builder().setLanguage("pt").setRegion("BR").build()

fun formatBrlFromCents(cents: Long): String {
    val format = NumberFormat.getCurrencyInstance(ptBrLocale)
    return format.format(cents / 100.0)
}

fun formatTimestampPtBr(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", ptBrLocale)
    return sdf.format(date)
}

fun formatDateOnlyPtBr(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val sdf = SimpleDateFormat("dd/MM/yyyy", ptBrLocale)
    return sdf.format(date)
}

/**
 * Normalizes YYYY-MM-DD, YYYY-M-D, DD/MM/YYYY, or DD-MM-YYYY to strict 10-char YYYY-MM-DD.
 * Returns null if the format or calendar date is invalid.
 */
fun normalizeBirthDateIso(rawInput: String): String? {
    val clean = rawInput.trim()
    if (clean.isEmpty()) return null

    val (year, month, day) = when {
        '/' in clean -> {
            val parts = clean.split("/")
            if (parts.size != 3) return null
            val d = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val y = parts[2].toIntOrNull() ?: return null
            Triple(y, m, d)
        }
        '-' in clean -> {
            val parts = clean.split("-")
            if (parts.size != 3) return null
            val p0 = parts[0].toIntOrNull() ?: return null
            val p1 = parts[1].toIntOrNull() ?: return null
            val p2 = parts[2].toIntOrNull() ?: return null
            if (parts[0].length == 4) Triple(p0, p1, p2) else Triple(p2, p1, p0)
        }
        clean.length == 8 && clean.all { it.isDigit() } -> {
            val d = clean.substring(0, 2).toIntOrNull() ?: return null
            val m = clean.substring(2, 4).toIntOrNull() ?: return null
            val y = clean.substring(4, 8).toIntOrNull() ?: return null
            Triple(y, m, d)
        }
        else -> return null
    }

    if (year !in 1900..2026 || month !in 1..12 || day !in 1..31) return null

    val birth = Calendar.getInstance().apply {
        isLenient = false
        set(year, month - 1, day)
    }
    return try {
        birth.timeInMillis
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    } catch (_: Exception) {
        null
    }
}

/**
 * Parses birth date (YYYY-MM-DD or DD/MM/YYYY) and computes integer age in years. Returns null if invalid.
 */
fun computeAgeYears(birthDateInput: String): Int? {
    val iso = normalizeBirthDateIso(birthDateInput) ?: return null
    val parts = iso.split("-")
    val year = parts[0].toInt()
    val month = parts[1].toInt()
    val day = parts[2].toInt()

    val today = Calendar.getInstance()
    val birth = Calendar.getInstance().apply {
        isLenient = false
        set(year, month - 1, day)
    }
    var age = today.get(Calendar.YEAR) - birth.get(Calendar.YEAR)
    if (today.get(Calendar.DAY_OF_YEAR) < birth.get(Calendar.DAY_OF_YEAR)) {
        age--
    }
    return age
}

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}
