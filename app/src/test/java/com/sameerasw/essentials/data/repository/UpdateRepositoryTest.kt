package com.sameerasw.essentials.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRepositoryTest {
    private fun release(tag: String, asset: String? = "https://github.com/Nes0x/Nesland/releases/download/$tag/Nesland-$tag.apk") =
        Release(
            tag = tag,
            publishedAt = "2026-01-01T00:00:00Z",
            htmlUrl = "https://github.com/Nes0x/Nesland/releases/tag/$tag",
            assets = asset?.let { listOf(ReleaseAsset(it)) },
        )

    @Test
    fun newerStableReleaseOffersDownload() {
        val next = requireNotNull(selectUpdate(listOf(release("v0.2.0"), release("v0.1.0")), "0.1.0"))
        assertTrue(next.isUpdateAvailable)
        assertEquals("0.2.0", next.versionName)
        assertEquals("https://github.com/Nes0x/Nesland/releases/download/v0.2.0/Nesland-v0.2.0.apk", next.downloadUrl)
        assertFalse(requireNotNull(selectUpdate(listOf(release("v0.1.0")), "0.1.0")).isUpdateAvailable)
    }

    @Test
    fun noEligibleReleaseReturnsNull() {
        assertNull(selectUpdate(emptyList(), "0.1.0"))
        assertNull(selectUpdate(listOf(Release("fork-v1.0-build.2")), "0.1.0"))
    }

    @Test
    fun draftsAndPreReleasesAreAlwaysExcluded() {
        val releases =
            listOf(
                release("v0.3.0").copy(draft = true),
                release("v0.3.0-beta.1").copy(prerelease = true),
                release("v0.4.0-rc.1"),
                release("v0.4.0").copy(prerelease = true),
                release("v0.2.0"),
            )
        val stable = requireNotNull(selectUpdate(releases, "0.1.0"))
        assertEquals("0.2.0", stable.versionName)
        assertNull(selectUpdate(releases.dropLast(1), "0.1.0"))
        assertTrue(requireNotNull(selectUpdate(listOf(release("v0.1.0")), "0.1.0-alpha.1")).isUpdateAvailable)
    }

    @Test
    fun prefersAppReleaseAssetAndIgnoresMissingAssets() {
        val withAssets =
            Release(
                tag = "v0.2.0",
                assets =
                    listOf(
                        ReleaseAsset("https://github.com/Nes0x/Nesland/releases/download/v0.2.0/checksums.txt"),
                        ReleaseAsset("https://github.com/Nes0x/Nesland/releases/download/v0.2.0/other.apk"),
                        ReleaseAsset("https://github.com/Nes0x/Nesland/releases/download/v0.2.0/app-release.apk"),
                    ),
            )
        val update = requireNotNull(selectUpdate(listOf(withAssets), "0.1.0"))
        assertTrue(update.downloadUrl.endsWith("/app-release.apk"))
        val missing = requireNotNull(selectUpdate(listOf(release("v0.2.0", null)), "0.1.0"))
        assertEquals("", missing.downloadUrl)
    }

    @Test fun onlyTheExactStableAssetAndRepositoryCanBeOpened() {
        val root = "https://github.com/Nes0x/Nesland/releases/download/v1.1.0/"
        for (bad in listOf(
            root + "Nesland-debug.apk", root + "Nesland-1.0.0.apk",
            root + "app-release.apk?redirect=x", root.replace("github.com", "example.org") + "app-release.apk",
        )) {
            val result = requireNotNull(selectUpdate(listOf(release("v1.1.0", bad).copy(htmlUrl = bad)), "1.0.0"))
            assertEquals("", result.downloadUrl)
            assertEquals("https://github.com/Nes0x/Nesland/releases/tag/v1.1.0", result.releaseUrl)
        }
        assertTrue(releaseAssets("../unknown").isEmpty())
    }
}
