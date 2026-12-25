package com.lentlog.app.domain

/**
 * Pure Kotlin helper for cleaning display names returned by Android's system contact picker.
 */
object ContactNameHelper {
    private val whitespaceRegex = Regex("\\s+")

    /**
     * Trims leading/trailing whitespace, collapses internal line breaks, tabs, and repeated
     * spaces to a single space, and returns `null` if the resulting name is blank.
     */
    fun sanitizePickedName(raw: String?): String? {
        if (raw == null) return null
        val cleaned = raw.trim().replace(whitespaceRegex, " ")
        return cleaned.ifEmpty { null }
    }
}
