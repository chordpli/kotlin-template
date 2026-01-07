package com.template.common.extension

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * String extensions
 */
fun String.toSlug(): String =
    this.lowercase()
        .replace(Regex("[^a-z0-9\\s-]"), "")
        .replace(Regex("\\s+"), "-")
        .replace(Regex("-+"), "-")
        .trim('-')

fun String.truncate(maxLength: Int, suffix: String = "..."): String =
    if (length <= maxLength) this else take(maxLength - suffix.length) + suffix

fun String?.orEmpty(): String = this ?: ""

fun String?.isNotNullOrBlank(): Boolean = !this.isNullOrBlank()

/**
 * Collection extensions
 */
inline fun <T> Iterable<T>.sumByLong(selector: (T) -> Long): Long {
    var sum = 0L
    for (element in this) {
        sum += selector(element)
    }
    return sum
}

fun <T> List<T>.second(): T = this[1]

fun <T> List<T>.secondOrNull(): T? = if (size >= 2) this[1] else null

fun <T> List<T>.takeIfNotEmpty(): List<T>? = ifEmpty { null }

/**
 * Nullable extensions
 */
inline fun <T, R> T?.ifNotNull(block: (T) -> R): R? = this?.let(block)

inline fun <T> T?.orElse(default: () -> T): T = this ?: default()

/**
 * Boolean extensions
 */
inline fun Boolean.ifTrue(block: () -> Unit): Boolean {
    if (this) block()
    return this
}

inline fun Boolean.ifFalse(block: () -> Unit): Boolean {
    if (!this) block()
    return this
}

/**
 * Time extensions
 */
fun Instant.toLocalDateTime(zoneId: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    LocalDateTime.ofInstant(this, zoneId)

fun LocalDateTime.toInstant(zoneId: ZoneId = ZoneId.systemDefault()): Instant =
    this.atZone(zoneId).toInstant()

fun Instant.format(pattern: String = "yyyy-MM-dd HH:mm:ss"): String =
    DateTimeFormatter.ofPattern(pattern)
        .withZone(ZoneId.systemDefault())
        .format(this)

/**
 * Try/Catch extensions
 */
inline fun <T> runCatchingOrNull(block: () -> T): T? =
    try {
        block()
    } catch (_: Exception) {
        null
    }
