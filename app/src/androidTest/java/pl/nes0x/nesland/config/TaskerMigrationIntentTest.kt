package pl.nes0x.nesland.config

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import pl.nes0x.nesland.integration.tasker.PluginHosts

@RunWith(AndroidJUnit4::class)
class TaskerMigrationIntentTest {
    private val source = Uri.parse("content://documents.example/document/export.prf.xml")
    private val unrelated = Uri.parse("content://documents.example/document/other.xml")

    @Test fun shareAndOpenAcceptOnlyOneGrantedXmlUri() {
        val share = Intent(Intent.ACTION_SEND).setType(TaskerMigrationTransfer.XML_TEXT)
            .putExtra(Intent.EXTRA_STREAM, source)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        assertEquals(source, sharedTaskerExportUri(share))
        share.clipData = ClipData.newRawUri("shared", source)
        assertEquals(source, sharedTaskerExportUri(share))

        val open = Intent(Intent.ACTION_VIEW).setDataAndType(source, TaskerMigrationTransfer.XML_APP)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        assertEquals(source, sharedTaskerExportUri(open))

        share.clipData = ClipData.newRawUri("different", unrelated)
        assertNull(sharedTaskerExportUri(share))
        share.clipData = ClipData.newRawUri("multiple", source).apply {
            addItem(ClipData.Item(unrelated))
        }
        assertNull(sharedTaskerExportUri(share))
        assertNull(sharedTaskerExportUri(Intent(Intent.ACTION_VIEW).setDataAndType(source, "text/plain")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)))
        assertNull(sharedTaskerExportUri(Intent(Intent.ACTION_VIEW).setDataAndType(source, TaskerMigrationTransfer.XML_TEXT)))
        assertNull(sharedTaskerExportUri(Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse("file:///private/export.prf.xml"), TaskerMigrationTransfer.XML_TEXT)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)))
        assertNull(sharedTaskerExportUri(Intent(Intent.ACTION_SEND_MULTIPLE)
            .setType(TaskerMigrationTransfer.XML_TEXT).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)))
    }

    @Test fun transferUsesExactlyOneReadOnlyUriAndTheInstalledTaskerPackage() {
        val copy = Uri.parse("content://pl.nes0x.nesland.fileprovider/cache/tasker-migration/example.prj.xml")
        for (mime in listOf(TaskerMigrationTransfer.XML_TEXT, TaskerMigrationTransfer.XML_APP, null)) {
            val intent = TaskerMigrationTransfer.viewIntent(copy, mime)
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertEquals(PluginHosts.TASKER, intent.`package`)
            assertEquals(copy, intent.data)
            assertEquals(mime, intent.type)
            assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags)
            assertEquals(1, intent.clipData?.itemCount)
            assertEquals(copy, intent.clipData?.getItemAt(0)?.uri)
            assertFalse(intent.hasExtra(Intent.EXTRA_TEXT))
        }
    }
}
