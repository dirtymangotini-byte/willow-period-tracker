package com.mangotini.willow.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The crash catcher writes the exception type, message and a short stack trace into ErrorLog. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CrashLoggerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ErrorLog.clear(context)
    }

    @Test
    fun recordCrash_writesTypeMessageAndShortStack() {
        ErrorLog.recordCrash(context, IllegalStateException("boom while saving"))
        val lines = ErrorLog.recent(context)
        assertEquals(1, lines.size)
        val line = lines.first()
        assertTrue("Missing type: $line", line.contains("IllegalStateException"))
        assertTrue("Missing message: $line", line.contains("boom while saving"))
        assertTrue("Missing stack frame: $line", line.contains("CrashLoggerTest"))
        assertTrue("Crash entry must stay on one line", !line.contains("\n"))
    }

    @Test
    fun formatCrash_isCompactAndLimited() {
        val error = RuntimeException("x".repeat(100))
        val text = CrashLogger.formatCrash(error)
        assertTrue(text.startsWith("Crash: java.lang.RuntimeException:"))
        val frameCount = text.substringAfterLast("[").substringBeforeLast("]").split(" <- ").size
        assertTrue("Expected at most 6 frames, got $frameCount", frameCount <= 6)
        assertTrue(text.length <= 600)
    }

    @Test
    fun recordCrash_keepsOnlyTheLastEntries() {
        repeat(ErrorLog.MAX_LINES + 10) { index ->
            ErrorLog.recordCrash(context, IllegalArgumentException("failure-$index"))
        }
        val lines = ErrorLog.recent(context)
        assertEquals(ErrorLog.MAX_LINES, lines.size)
        assertTrue(lines.last().contains("failure-${ErrorLog.MAX_LINES + 9}"))
        assertTrue(lines.none { it.contains("failure-0 ") })
    }

    @Test
    fun install_setsAHandlerAndRecordDoesNotThrow() {
        val original = Thread.getDefaultUncaughtExceptionHandler()
        try {
            CrashLogger.install(context)
            assertNotNull(Thread.getDefaultUncaughtExceptionHandler())
            CrashLogger.record(context, RuntimeException("recorded"))
            assertTrue(ErrorLog.recent(context).any { it.contains("RuntimeException") && it.contains("recorded") })
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(original)
        }
    }
}
