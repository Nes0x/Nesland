/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Background Services & Receivers
 * File: DownloadUpdateReceiver.kt
 * Description: Background service component for DownloadUpdateReceiver.kt.
 */

package com.sameerasw.essentials.services.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.sameerasw.essentials.utils.ApkDownload
import kotlinx.coroutines.coroutineScope

class DownloadUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action == "pl.nes0x.nesland.ACTION_DOWNLOAD_UPDATE") {
            val downloadUrl = intent.getStringExtra("download_url") ?: return
            val version = intent.getStringExtra("version") ?: ""

            val request = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
                .setInputData(workDataOf("url" to downloadUrl, "version" to version))
                .build()
            val pending = goAsync()
            try {
                WorkManager.getInstance(context)
                    .enqueueUniqueWork("nesland-apk", ExistingWorkPolicy.KEEP, request)
                    .result.addListener({ pending.finish() }, ContextCompat.getMainExecutor(context))
            } catch (_: IllegalStateException) {
                pending.finish()
                android.widget.Toast.makeText(context, pl.nes0x.nesland.R.string.update_apk_failed, android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
}

/** Keep notification downloads alive after Android releases the broadcast receiver. */
class UpdateDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = coroutineScope {
        val url = inputData.getString("url") ?: return@coroutineScope Result.failure()
        val version = inputData.getString("version") ?: return@coroutineScope Result.failure()
        val download = ApkDownload.start(applicationContext, url, version, notificationScope = this)
            ?: return@coroutineScope Result.failure()
        if (download.await()) Result.success() else Result.failure()
    }
}
