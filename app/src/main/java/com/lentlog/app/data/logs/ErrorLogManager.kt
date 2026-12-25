package com.lentlog.app.data.logs

import android.content.Context
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

@Serializable
data class ErrorLogEntry(
    val id: String,
    val timestampMillis: Long,
    val type: String,
    val source: String,
    val versionName: String,
    val versionCode: Int,
    val androidRelease: String,
    val device: String,
    val threadName: String,
    val exceptionClass: String,
    val message: String,
    val stackTrace: String
)

/**
 * Offline, privacy-preserving local error log manager.
 *
 * Stores at most [MAX_ENTRIES] entries in `filesDir/logs/error_logs.json`, truncating each stack
 * trace to [MAX_STACK_TRACE_BYTES] UTF-8 bytes. Never stores person names, remarks, amounts,
 * document paths, or backup contents.
 */
object ErrorLogManager {
    const val MAX_ENTRIES = 15
    const val MAX_STACK_TRACE_BYTES = 16 * 1024
    const val TYPE_CRASH = "Crash"
    const val TYPE_ERROR = "Error"

    private const val LOGS_DIR = "logs"
    private const val LOGS_FILE = "error_logs.json"
    private const val TRUNCATION_SUFFIX = "\n… [truncated]"
    private const val MAX_MESSAGE_CHARS = 300

    private val lock = Any()
    private val crashHandlerInstalled = AtomicBoolean(false)
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val listSerializer = ListSerializer(ErrorLogEntry.serializer())

    /**
     * Installs an uncaught-exception handler that synchronously persists crash metadata and
     * always chains to the previous default handler so Android terminates normally.
     */
    fun installCrashHandler(context: Context) {
        if (!crashHandlerInstalled.compareAndSet(false, true)) return
        val appContext = context.applicationContext ?: context
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                runCatching {
                    val entry = buildEntry(
                        context = appContext,
                        type = TYPE_CRASH,
                        source = "Uncaught",
                        threadName = thread.name,
                        throwable = throwable
                    )
                    persistEntry(appContext, entry)
                }
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    /**
     * Records a non-fatal error locally without leaking user content or crashing the caller.
     */
    fun recordNonFatal(
        context: Context,
        source: String,
        throwable: Throwable
    ) {
        val appContext = context.applicationContext ?: context
        runCatching {
            val entry = buildEntry(
                context = appContext,
                type = TYPE_ERROR,
                source = source,
                threadName = Thread.currentThread().name,
                throwable = throwable
            )
            persistEntry(appContext, entry)
        }
    }

    fun getLogs(context: Context): List<ErrorLogEntry> {
        val file = logFile(context)
        return synchronized(lock) {
            if (!file.exists()) return@synchronized emptyList()
            runCatching {
                decodeLogs(file.readText(Charsets.UTF_8))
            }.getOrDefault(emptyList())
        }
    }

    fun getLogCount(context: Context): Int = getLogs(context).size

    fun clearLogs(context: Context) {
        val file = logFile(context)
        synchronized(lock) {
            runCatching {
                if (file.exists()) file.delete()
            }
        }
    }

    /** Pure JVM helper: inserts [entry] at the front and keeps at most [maxEntries]. */
    fun appendAndRotate(
        existing: List<ErrorLogEntry>,
        entry: ErrorLogEntry,
        maxEntries: Int = MAX_ENTRIES
    ): List<ErrorLogEntry> {
        if (maxEntries <= 0) return emptyList()
        return (listOf(entry) + existing).take(maxEntries)
    }

    /** Pure JVM helper: truncates [raw] so its UTF-8 encoding never exceeds [maxBytes]. */
    fun truncateUtf8Bytes(raw: String, maxBytes: Int = MAX_STACK_TRACE_BYTES): String {
        val bytes = raw.toByteArray(Charsets.UTF_8)
        if (bytes.size <= maxBytes) return raw

        val suffixBytes = TRUNCATION_SUFFIX.toByteArray(Charsets.UTF_8)
        if (maxBytes <= suffixBytes.size) {
            return String(bytes, 0, maxBytes.coerceAtLeast(0), Charsets.UTF_8)
        }

        val budget = maxBytes - suffixBytes.size
        // Trim back to a valid UTF-8 character boundary.
        var end = budget
        while (end > 0 && (bytes[end].toInt() and 0xC0) == 0x80) {
            end--
        }
        return String(bytes, 0, end, Charsets.UTF_8) + TRUNCATION_SUFFIX
    }

    /** Pure JVM helper: encodes entries to JSON. */
    fun encodeLogs(entries: List<ErrorLogEntry>): String {
        return json.encodeToString(listSerializer, entries)
    }

    /** Pure JVM helper: decodes JSON entries safely, returning empty list on invalid data. */
    fun decodeLogs(raw: String): List<ErrorLogEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(listSerializer, raw).take(MAX_ENTRIES)
        }.getOrDefault(emptyList())
    }

    /** Pure JVM helper: formats a single entry cleanly for copy/share. */
    fun formatEntryForShare(entry: ErrorLogEntry): String {
        val timestamp = formatTimestamp(entry.timestampMillis)
        return buildString {
            appendLine("[${entry.type}] ${entry.source} — $timestamp")
            appendLine("App: v${entry.versionName} (${entry.versionCode})")
            appendLine("Device: ${entry.device} | Android ${entry.androidRelease}")
            appendLine("Thread: ${entry.threadName}")
            append("Exception: ${entry.exceptionClass}")
            if (entry.message.isNotBlank()) {
                append(": ${entry.message}")
            }
            if (entry.stackTrace.isNotBlank()) {
                appendLine()
                append(entry.stackTrace)
            }
        }
    }

    /** Pure JVM helper: formats all entries for bulk copy/share. */
    fun formatAllForShare(entries: List<ErrorLogEntry>): String {
        if (entries.isEmpty()) return "No errors recorded."
        return buildString {
            appendLine("LentLog Error Logs (${entries.size})")
            appendLine("================================")
            entries.forEachIndexed { index, entry ->
                append(formatEntryForShare(entry))
                if (index < entries.lastIndex) {
                    appendLine()
                    appendLine()
                    appendLine("--------------------------------")
                }
            }
        }
    }

    fun formatTimestamp(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.ENGLISH)
        return formatter.format(Date(timestampMillis))
    }

    private fun buildEntry(
        context: Context,
        type: String,
        source: String,
        threadName: String,
        throwable: Throwable
    ): ErrorLogEntry {
        val pkgInfo = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val versionCode = pkgInfo?.let { PackageInfoCompat.getLongVersionCode(it).toInt() } ?: 0
        val versionName = pkgInfo?.versionName.takeUnless { it.isNullOrBlank() } ?: "unknown"
        val device = listOfNotNull(
            Build.MANUFACTURER?.trim()?.takeIf { it.isNotEmpty() },
            Build.MODEL?.trim()?.takeIf { it.isNotEmpty() }
        ).joinToString(" ").ifBlank { "Unknown device" }
        val androidRelease = "${Build.VERSION.RELEASE ?: "?"} (API ${Build.VERSION.SDK_INT})"

        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val truncatedTrace = truncateUtf8Bytes(sw.toString(), MAX_STACK_TRACE_BYTES)

        val safeMessage = throwable.message
            ?.trim()
            ?.replace(Regex("\\s+"), " ")
            ?.take(MAX_MESSAGE_CHARS)
            .orEmpty()

        return ErrorLogEntry(
            id = UUID.randomUUID().toString(),
            timestampMillis = System.currentTimeMillis(),
            type = type,
            source = source.ifBlank { "App" },
            versionName = versionName,
            versionCode = versionCode,
            androidRelease = androidRelease,
            device = device,
            threadName = threadName.ifBlank { "unknown" },
            exceptionClass = throwable::class.java.name,
            message = safeMessage,
            stackTrace = truncatedTrace
        )
    }

    private fun persistEntry(context: Context, entry: ErrorLogEntry) {
        val file = logFile(context)
        synchronized(lock) {
            runCatching {
                file.parentFile?.mkdirs()
                val existing = if (file.exists()) {
                    runCatching { decodeLogs(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
                } else {
                    emptyList()
                }
                val updated = appendAndRotate(existing, entry, MAX_ENTRIES)
                val encoded = encodeLogs(updated)
                val tmp = File(file.parentFile, "$LOGS_FILE.tmp")
                tmp.writeText(encoded, Charsets.UTF_8)
                if (!tmp.renameTo(file)) {
                    file.writeText(encoded, Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }

    private fun logFile(context: Context): File {
        return File(File(context.applicationContext.filesDir, LOGS_DIR), LOGS_FILE)
    }
}
