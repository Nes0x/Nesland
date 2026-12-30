/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Module
 * File: WhatsNewState.kt
 * Description: Process-wide observable state for the revision-based new and changed feature indicators.
 */

package com.sameerasw.essentials.ui.state

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.setValue
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import com.sameerasw.essentials.domain.registry.WhatsNewSummary
import com.sameerasw.essentials.domain.registry.WhatsNewSummaryKind

/** Dismissal is local UI metadata, not imported configuration or a day-based timeout. */
object WhatsNewState {
    private const val PREFS_NAME = "nesland_whats_new"
    private const val ACKNOWLEDGED_REVISION = "acknowledged_revision"
    private const val SUMMARY_READ_REVISION = "summary_read_revision"
    private const val SHOW_HIGHLIGHTS = "show_highlights"
    private const val WELCOME_REVISION = "welcome_revision"

    private var acknowledgedThrough by mutableIntStateOf(Int.MAX_VALUE)
    private val highlights by derivedStateOf { WhatsNewRegistry.highlightsAfter(acknowledgedThrough) }
    var showHighlights by mutableStateOf(true)
        private set
    val enabled: Boolean get() = showHighlights && highlights.hasChanges

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun init(context: Context) {
        val stored = prefs(context)
        // Establish a fresh install's baseline once, independently of summary dismissal.
        if (!stored.contains(ACKNOWLEDGED_REVISION) && !stored.contains(SUMMARY_READ_REVISION)) {
            stored.edit()
                .putInt(ACKNOWLEDGED_REVISION, WhatsNewRegistry.latestRevision)
                .putInt(WELCOME_REVISION, WhatsNewRegistry.latestRevision)
                .apply()
        }
        acknowledgedThrough = stored.getInt(ACKNOWLEDGED_REVISION, 0)
        showHighlights = stored.getBoolean(SHOW_HIGHLIGHTS, true)
    }

    /** Turning off highlights hides every mark, not the unread revision history or summary. */
    fun setShowHighlights(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(SHOW_HIGHLIGHTS, enabled).apply()
        showHighlights = enabled
    }

    fun clearAll(context: Context) {
        val stored = prefs(context)
        val revision = maxOf(stored.getInt(ACKNOWLEDGED_REVISION, 0), WhatsNewRegistry.latestRevision)
        stored.edit().putInt(ACKNOWLEDGED_REVISION, revision).apply()
        acknowledgedThrough = revision
    }

    fun pendingSummary(context: Context): WhatsNewSummary {
        val stored = prefs(context)
        val readThrough = stored.getInt(SUMMARY_READ_REVISION, 0)
        val installed = stored.getInt(WELCOME_REVISION, 0)
        return when {
            readThrough > 0 -> WhatsNewSummary(WhatsNewSummaryKind.UPDATE, WhatsNewRegistry.releaseSummaryForUpdate(readThrough))
            installed == WhatsNewRegistry.latestRevision -> WhatsNewSummary(WhatsNewSummaryKind.WELCOME, WhatsNewRegistry.launchSummary)
            // An upgrade can arrive before the first sheet was dismissed. Keep its update readable.
            else -> WhatsNewSummary(WhatsNewSummaryKind.UPDATE, WhatsNewRegistry.latestSummary)
        }
    }

    /** The Settings replay also retains older unread notes when skipping a release. */
    fun replaySummary(context: Context): WhatsNewSummary {
        val pending = pendingSummary(context)
        val unreadUpdates = pending.notes.takeIf { pending.kind == WhatsNewSummaryKind.UPDATE }.orEmpty()
        return WhatsNewSummary(
            WhatsNewSummaryKind.UPDATE,
            (unreadUpdates + WhatsNewRegistry.latestSummary).distinctBy { it.title },
        )
    }

    /** Reading release notes does not acknowledge the independent feature highlights. */
    fun markSummaryRead(context: Context) {
        val stored = prefs(context)
        stored.edit()
            .putInt(SUMMARY_READ_REVISION, maxOf(stored.getInt(SUMMARY_READ_REVISION, 0), WhatsNewRegistry.latestRevision))
            .apply()
    }

    fun isNewFeature(featureId: String?): Boolean = showHighlights && featureId != null && featureId in highlights.features
    fun isNewSetting(featureId: String?, key: String): Boolean =
        showHighlights && featureId != null && WhatsNewRegistry.matchesSetting(highlights, featureId, key)
}
