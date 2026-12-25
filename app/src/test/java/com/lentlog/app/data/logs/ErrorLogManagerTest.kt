package com.lentlog.app.data.logs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorLogManagerTest {

    private fun sampleEntry(index: Int, stackTrace: String = "trace-$index"): ErrorLogEntry {
        return ErrorLogEntry(
            id = "id-$index",
            timestampMillis = 1_700_000_000_000L + index,
            type = if (index % 2 == 0) ErrorLogManager.TYPE_CRASH else ErrorLogManager.TYPE_ERROR,
            source = "Unit test",
            versionName = "0.1.7-test.1",
            versionCode = 10,
            androidRelease = "16 (API 36)",
            device = "Test Phone",
            threadName = "main",
            exceptionClass = "java.lang.IllegalStateException",
            message = "Failure $index",
            stackTrace = stackTrace
        )
    }

    @Test
    fun appendAndRotateCapsEntriesAtFifteenKeepingNewestFirst() {
        var logs = emptyList<ErrorLogEntry>()
        for (i in 1..20) {
            logs = ErrorLogManager.appendAndRotate(logs, sampleEntry(i))
        }
        assertEquals(ErrorLogManager.MAX_ENTRIES, logs.size)
        assertEquals("id-20", logs.first().id)
        assertEquals("id-6", logs.last().id)
    }

    @Test
    fun truncateUtf8BytesCapsAtSixteenKilobytesAndHandlesMultibyteChars() {
        val shortTrace = "java.lang.RuntimeException: boom"
        assertEquals(shortTrace, ErrorLogManager.truncateUtf8Bytes(shortTrace))

        val hugeAscii = "A".repeat(25_000)
        val truncatedAscii = ErrorLogManager.truncateUtf8Bytes(hugeAscii)
        assertTrue(truncatedAscii.toByteArray(Charsets.UTF_8).size <= ErrorLogManager.MAX_STACK_TRACE_BYTES)
        assertTrue(truncatedAscii.endsWith("[truncated]"))

        val hugeMultibyte = "₹".repeat(10_000) // 3 bytes each = 30 KB
        val truncatedMulti = ErrorLogManager.truncateUtf8Bytes(hugeMultibyte)
        assertTrue(truncatedMulti.toByteArray(Charsets.UTF_8).size <= ErrorLogManager.MAX_STACK_TRACE_BYTES)
        assertTrue(truncatedMulti.endsWith("[truncated]"))
    }

    @Test
    fun encodeAndDecodeLogsRoundTripAndIgnoreCorruptInput() {
        val original = listOf(sampleEntry(2), sampleEntry(1))
        val json = ErrorLogManager.encodeLogs(original)
        val decoded = ErrorLogManager.decodeLogs(json)
        assertEquals(original, decoded)

        assertTrue(ErrorLogManager.decodeLogs("").isEmpty())
        assertTrue(ErrorLogManager.decodeLogs("{broken json").isEmpty())
    }
}
