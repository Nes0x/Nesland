package pl.nes0x.nesland.config

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import pl.nes0x.nesland.integration.api.IslandApiAccess
import pl.nes0x.nesland.integration.tasker.PluginHosts
import pl.nes0x.nesland.migration.TaskerXmlMigration
import java.io.File

/**
 * Tasker's documented XML-file open path. It is not a silent import API.
 * Resolve only an installed Tasker handler and transfer the private copy directly to it.
 */
internal object TaskerMigrationTransfer {
    const val XML_TEXT = "text/xml"
    const val XML_APP = "application/xml"
    internal val xmlTypes = setOf(XML_TEXT, XML_APP)
    private const val CACHE_DIR = "tasker-migration"
    private const val FILE_PREFIX = "migration-"
    private const val LIFETIME_MS = 10 * 60 * 1000L

    internal data class Prepared(
        val file: File,
        val uri: Uri,
        val intent: Intent,
    )

    /** Only the exact content URI and its read permission are sent, never broad storage access. */
    internal fun viewIntent(uri: Uri, mime: String?): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            if (mime == null) data = uri else setDataAndType(uri, mime)
            setPackage(PluginHosts.TASKER)
            clipData = ClipData.newRawUri("Tasker XML", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    /** IO only. The caller must have explicitly reviewed the import before invoking this. */
    fun prepare(context: Context, plan: TaskerXmlMigration.Plan, includeExistingKey: Boolean): Prepared? {
        val app = context.applicationContext
        var temporary: File? = null
        return runCatching {
            require(plan.converted > 0)
            val dir = File(app.cacheDir, CACHE_DIR)
            cleanup(app)
            require(dir.isDirectory || dir.mkdirs())
            val suffix = plan.kind.filename.removePrefix("nesland-migrated")
            val file = File.createTempFile(FILE_PREFIX, suffix, dir)
            temporary = file
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val intent = resolvedIntent(app, uri) ?: return@runCatching null
            val key = if (includeExistingKey) requireNotNull(IslandApiAccess.existingToken(app)) else null
            file.outputStream().use { plan.writeCopy(it, key) }
            Prepared(file, uri, intent).also { prepared ->
                Handler(Looper.getMainLooper()).postDelayed({ expire(app, prepared) }, LIFETIME_MS)
            }
        }.getOrNull().also { if (it == null) temporary?.delete() }
    }

    private fun resolvedIntent(context: Context, uri: Uri): Intent? {
        for (mime in listOf(XML_TEXT, XML_APP, null)) {
            val probe = viewIntent(uri, mime)
            val handler = context.packageManager.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
                ?: continue
            if (handler.packageName != PluginHosts.TASKER || !handler.exported || !handler.enabled ||
                !handler.applicationInfo.enabled) continue
            return probe.setComponent(ComponentName(handler.packageName, handler.name))
        }
        // Some versions only support import through the Tasks/Profiles/Projects tab.
        return null
    }

    /** Launch only after the explicit import button; this reports handoff, not import success. */
    fun open(context: Context, prepared: Prepared): Boolean {
        val app = context.applicationContext
        val opened = runCatching { context.startActivity(prepared.intent); true }.getOrDefault(false)
        if (!opened) expire(app, prepared)
        return opened
    }

    private fun expire(context: Context, prepared: Prepared) {
        runCatching {
            context.revokeUriPermission(PluginHosts.TASKER, prepared.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        prepared.file.delete()
    }

    /** If the process died before the timed cleanup, remove stale private cache copies next time. */
    fun cleanup(context: Context) {
        val dir = File(context.cacheDir, CACHE_DIR)
        val cutoff = System.currentTimeMillis() - LIFETIME_MS
        dir.listFiles()?.filter { it.isFile && it.name.startsWith(FILE_PREFIX) && it.lastModified() <= cutoff }
            ?.forEach { file ->
                runCatching {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    context.revokeUriPermission(PluginHosts.TASKER, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                file.delete()
            }
    }
}
