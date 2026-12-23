package com.mangotini.willow.updates

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.mangotini.willow.data.ErrorLog
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** A bad or missing update file gives a readable error and never throws. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class UpdateManagerTest {

    private lateinit var context: Context
    private lateinit var manager: UpdateManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        manager = UpdateManager(context)
        ErrorLog.clear(context)
    }

    @Test
    fun install_missingFile_returnsErrorWithoutThrowing() {
        val result = manager.install(File(context.cacheDir, "missing-update.apk"))
        assertTrue("Expected Error, got $result", result is UpdateResult.Error)
    }

    @Test
    fun install_junkFile_returnsErrorWithoutThrowing() {
        val junk = File(context.cacheDir, "junk-update.apk")
        junk.writeText("this is not an APK")
        val result = manager.install(junk)
        assertTrue("Expected Error, got $result", result is UpdateResult.Error)
        assertTrue("Expected Error, got $result", manager.installCheck(junk) is UpdateResult.Error)
    }
}
