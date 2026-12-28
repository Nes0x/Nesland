/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Data & Repository Layer
 * File: UpdateRepository.kt
 * Description: Checks GitHub releases of Nes0x/Nesland for app updates.
 */

package com.sameerasw.essentials.data.repository

import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import com.sameerasw.essentials.domain.model.UpdateInfo
import com.sameerasw.essentials.utils.AppVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.BuildConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class UpdateRepository {
    suspend fun checkForUpdates(): UpdateInfo? =
        withContext(Dispatchers.IO) {
            selectUpdate(fetchReleases(), BuildConfig.VERSION_NAME)
        }

    private fun fetchReleases(): List<Release> {
        val url = URL("https://api.github.com/repos/$REPO/releases?per_page=30")
        val connection = url.openConnection() as HttpURLConnection
        return try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return emptyList()
            connection.inputStream.bufferedReader().use { reader ->
                Gson().fromJson(reader, Array<Release>::class.java).orEmpty().filterNotNull()
            }
        } catch (_: IOException) {
            emptyList()
        } catch (_: JsonParseException) {
            emptyList()
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val REPO = "Nes0x/Nesland"
        const val TIMEOUT_MS = 15_000
    }
}

@Keep
internal data class Release(
    @SerializedName("tag_name") val tag: String?,
    @SerializedName("published_at") val publishedAt: String? = null,
    @SerializedName("html_url") val htmlUrl: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val body: String? = null,
    val assets: List<ReleaseAsset?>? = null,
)

@Keep
internal data class ReleaseAsset(
    @SerializedName("browser_download_url") val url: String?,
)

private val stableVersionTag = Regex("""v[0-9]{1,9}(?:\.[0-9]{1,9}){0,3}""")

private const val RELEASES = "https://github.com/Nes0x/Nesland/releases"

internal fun releaseAssets(version: String): List<String> {
    if (!stableVersionTag.matches("v$version")) return emptyList()
    val base = "$RELEASES/download/v$version/"
    return listOf("Nesland-$version.apk", "Nesland-v$version.apk", "app-release.apk").map { base + it }
}

internal fun selectUpdate(
    releases: List<Release>,
    currentVersion: String,
): UpdateInfo? {
    val latest =
        releases
            .filter { !it.draft && !it.prerelease }
            .filter { it.tag?.matches(stableVersionTag) == true }
            .maxByOrNull { AppVersion.parse(it.tag!!.removePrefix("v")) }
            ?: return null
    val latestVersion = latest.tag!!.removePrefix("v")
    val assetUrls = latest.assets.orEmpty().mapNotNull { it?.url }
    val apk = releaseAssets(latestVersion).firstOrNull { it in assetUrls }
    return UpdateInfo(
        versionName = latestVersion,
        releaseNotes = latest.body.orEmpty(),
        downloadUrl = apk.orEmpty(),
        releaseUrl = "$RELEASES/tag/v$latestVersion",
        isUpdateAvailable = AppVersion.isNewer(currentVersion, latestVersion),
    )
}
