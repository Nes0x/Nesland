package com.sameerasw.essentials.utils

import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import com.sameerasw.essentials.data.repository.releaseAssets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.BuildConfig
import pl.nes0x.nesland.R
import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import java.io.File

object ApkDownload {
    private const val POLL_MS = 300L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    val progress = MutableStateFlow<Int?>(null)

    @Synchronized
    fun start(
        context: Context,
        url: String,
        version: String,
        notificationScope: CoroutineScope? = null,
    ): Deferred<Boolean>? {
        val notifications = notificationScope != null
        if (job?.isCompleted == false || url !in releaseAssets(version) ||
            !AppVersion.isNewer(BuildConfig.VERSION_NAME, version)) return null
        val apkName = "Nesland-$version"
        val appContext = context.applicationContext
        progress.value = 0
        val download =
            (notificationScope ?: scope).async(Dispatchers.IO) {
                val manager = appContext.getSystemService(DownloadManager::class.java)
                var downloadId: Long? = null
                var privateCopy: File? = null
                var isDownloaded = false
                try {
                    AutoBackupManager.backupBeforeUpdate(appContext)
                    val folder = requireNotNull(appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS))
                    val file = File(folder, "$apkName.apk")
                    if (file.exists()) check(file.delete())
                    if (notifications) UpdateNotificationHelper.showDownloadProgressNotification(appContext, 0)
                    val id =
                        manager.enqueue(
                            DownloadManager
                                .Request(url.toUri())
                                .setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, "$apkName.apk"),
                        )
                    downloadId = id
                    while (isActive) {
                        delay(POLL_MS)
                        val status =
                            manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                                if (!cursor.moveToFirst()) return@use DownloadManager.STATUS_FAILED
                                val downloaded =
                                    cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                                val total =
                                    cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                                if (total > 0) {
                                    val percent = (downloaded * 100L / total).toInt().coerceIn(0, 99)
                                    if (notifications && progress.value != percent) {
                                        UpdateNotificationHelper.showDownloadProgressNotification(appContext, percent)
                                    }
                                    progress.value = percent
                                }
                                cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                            }
                        if (status == DownloadManager.STATUS_SUCCESSFUL) {
                            // Verify the exact private copy that the installer can read, even on legacy storage.
                            val updates = File(appContext.cacheDir, "updates")
                            check(updates.isDirectory || updates.mkdirs())
                            val candidate = File(updates, "$apkName-$id.apk")
                            privateCopy = candidate
                            file.copyTo(candidate, overwrite = true)
                            val install = verifiedInstaller(appContext, candidate, version)
                            ensureActive()
                            if (notifications) {
                                val pending = PendingIntent.getActivity(
                                    appContext, 2, install, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                                )
                                UpdateNotificationHelper.showInstallNotification(appContext, pending)
                            } else {
                                withContext(Dispatchers.Main) { appContext.startActivity(install) }
                            }
                            isDownloaded = true
                            break
                        }
                        check(status != DownloadManager.STATUS_FAILED)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(appContext, R.string.update_apk_failed, Toast.LENGTH_LONG).show()
                    }
                } finally {
                    downloadId?.let { runCatching { manager.remove(it) } }
                    if (!isDownloaded) {
                        privateCopy?.delete()
                        if (notifications) runCatching { UpdateNotificationHelper.cancelNotification(appContext) }
                    }
                    progress.value = null
                }
                isDownloaded
            }
        job = download
        return download
    }

    /** Only offer a newer production APK for this application and signing identity. */
    @Suppress("DEPRECATION")
    private fun verifiedInstaller(context: Context, file: File, version: String): Intent {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val archive = requireNotNull(pm.getPackageArchiveInfo(file.absolutePath, flags))
        val current = pm.getPackageInfo(context.packageName, flags)
        check(archive.packageName == current.packageName && archive.versionName == version)
        check(requireNotNull(archive.applicationInfo).flags and ApplicationInfo.FLAG_DEBUGGABLE == 0)
        if (Build.VERSION.SDK_INT >= 28) {
            check(archive.longVersionCode > current.longVersionCode)
            val trusted = requireNotNull(current.signingInfo).apkContentsSigners.toSet()
            check(trusted.isNotEmpty() && trusted == requireNotNull(archive.signingInfo).apkContentsSigners.toSet())
        } else {
            check(archive.versionCode > current.versionCode)
            val trusted = current.signatures.orEmpty().toSet()
            check(trusted.isNotEmpty() && trusted == archive.signatures.orEmpty().toSet())
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Synchronized
    fun cancel() {
        job?.cancel()
        progress.value = null
    }
}
