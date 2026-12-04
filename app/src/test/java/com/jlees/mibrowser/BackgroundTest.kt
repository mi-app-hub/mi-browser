package com.jlees.mibrowser

import com.jlees.mibrowser.logic.safely
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.Executor

/** Work on a background thread that throws is reported, not left to crash mi (an extension's call gets its answer). */
class BackgroundTest {
    private val now = Executor { it.run() } // runs the task here, so a thrown error would reach this test

    @Test fun aFailingTaskIsReportedNotThrown() {
        var why: String? = null
        now.safely({ why = it.message }) { throw java.io.FileNotFoundException("gone") }
        assertEquals("gone", why)
        var ran = false
        now.safely({ why = "no" }) { ran = true }
        assertEquals(true, ran); assertEquals("gone", why) // a task that works doesn't hear of failure
    }
}
