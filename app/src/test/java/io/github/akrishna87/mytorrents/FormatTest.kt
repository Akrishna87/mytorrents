package io.github.akrishna87.mytorrents

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun durations() {
        assertEquals("45 s", formatDuration(45))
        assertEquals("3 h 5 min", formatDuration(3 * 3600 + 5 * 60))
        assertEquals("1 day", formatDuration(86400))
        assertEquals("1 day", formatDuration(2 * 86400 - 1))
        assertEquals("2 days", formatDuration(2 * 86400))
    }

    @Test
    fun bytes() {
        assertEquals("12 B", formatBytes(12))
        assertEquals("1.5 KB", formatBytes(1536))
        assertEquals("1.4 GB", formatBytes(1_503_238_553))
    }
}
