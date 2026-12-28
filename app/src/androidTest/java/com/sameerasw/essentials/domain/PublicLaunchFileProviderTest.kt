package com.sameerasw.essentials.domain

import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Android path canonicalization uses Unix separators, unlike a Windows JVM. */
@RunWith(AndroidJUnit4::class)
class PublicLaunchFileProviderTest {
    @Test fun grantsAreLimitedToDedicatedShareDirectories() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        fun uri(name: String) = FileProvider.getUriForFile(
            app, app.packageName + ".fileprovider", File(app.cacheDir, name),
        )
        for (dir in listOf("tasker-migration", "crash_report_shares", "configs", "updates")) {
            assertEquals("content", uri("$dir/share.txt").scheme)
        }
        assertThrows(IllegalArgumentException::class.java) { uri("temp_album_art.png") }
        assertThrows(IllegalArgumentException::class.java) { uri("configs/../private.txt") }
    }
}
