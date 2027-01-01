/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: System UI & Status Bar Controls
 * File: StatusBarManager.kt
 * Description: Manages System UI status bar disable flags, quick settings panel expansion,
 * and lock screen security restrictions via IStatusBarService over Shizuku with shell fallback.
 */

package com.sameerasw.essentials.utils

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Looper
import android.util.Log
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.controller.StatusBarServiceController
import java.util.concurrent.Executors

/** A deferred wake refresh is valid only for the same screen and compatibility session. */
internal data class StatusBarWakeTicket(val generation: Long, val compatibilityEpoch: Long) {
    fun isCurrent(generation: Long, compatibilityEpoch: Long, eligible: Boolean): Boolean =
        eligible && this.generation == generation && this.compatibilityEpoch == compatibilityEpoch
}

object StatusBarManager {
    // Disable request flags (Official flags from AOSP StatusBarShellCommand)
    const val FLAG_NONE = "none"
    const val FLAG_SEARCH = "search"
    const val FLAG_HOME = "home"
    const val FLAG_RECENTS = "recents"
    const val FLAG_NOTIFICATION_PEEK = "notification-peek"
    const val FLAG_STATUSBAR_EXPANSION = "statusbar-expansion"
    const val FLAG_SYSTEM_ICONS = "system-icons"
    const val FLAG_CLOCK = "clock"
    const val FLAG_NOTIFICATION_ICONS = "notification-icons"
    const val FLAG_QUICK_SETTINGS = "quick-settings"
    const val REQUESTER_CLOCK_ON_LAUNCHER = "ClockOnLauncher"

    private enum class Transport {
        BINDER,
        SHELL,
    }

    private val disableRequests = mutableMapOf<String, Set<String>>()
    private val stateLock = Any()
    private val ipcLock = Any()
    private val dispatchExecutor =
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "statusbar-disable").apply { isDaemon = true }
        }

    private const val TAG = "StatusBarManager"
    private var lastAppliedFlags: Set<String>? = null
    private var activeTransport: Transport? = null
    private var shellTokenClearedThisProcess: Boolean = false
    private var reconcilePending: Boolean = false
    private var hasDispatchedNonEmpty: Boolean = false
    private var dispatchScheduled: Boolean = false
    private var stateEpoch: Int = 0

    /**
     * Request disabling specific status bar features.
     * @param context [Context] Context to run privileged status bar updates
     * @param requesterId [String] Unique ID of the module (e.g., "ScreenLockedSecurity")
     * @param flags [Set<String>] Set of flags to disable
     */
    fun requestDisable(
        context: Context,
        requesterId: String,
        flags: Set<String>,
    ) {
        synchronized(stateLock) { disableRequests[requesterId] = flags }
        update(context)
    }

    /**
     * Restore status bar features for a specific module.
     * @param context [Context] Context to run privileged status bar updates
     * @param requesterId [String] Unique ID of the module
     */
    fun requestRestore(
        context: Context,
        requesterId: String,
    ) {
        val removed = synchronized(stateLock) { disableRequests.remove(requesterId) != null }
        if (removed) update(context)
    }

    private fun addPersistentFlags(
        context: Context,
        flags: MutableSet<String>,
    ) {
        val prefs = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
        val isHideSystemIcons = prefs.getBoolean(SettingsRepository.KEY_HIDE_SYSTEM_ICONS, false)
        val isHideSystemIconsLockedOnly = prefs.getBoolean(SettingsRepository.KEY_HIDE_SYSTEM_ICONS_LOCKED_ONLY, false)
        val locked = isHideSystemIcons && isHideSystemIconsLockedOnly &&
            context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        if (shouldHidePersistentSystemIcons(isHideSystemIcons, isHideSystemIconsLockedOnly, locked)) {
            flags.add(FLAG_SYSTEM_ICONS)
        }
        if (prefs.getBoolean(SettingsRepository.KEY_HIDE_CLOCK, false)) flags.add(FLAG_CLOCK)
        if (prefs.getBoolean(SettingsRepository.KEY_HIDE_NOTIFICATION_ICONS, false)) flags.add(FLAG_NOTIFICATION_ICONS)
        if (prefs.getBoolean(SettingsRepository.KEY_HIDE_GESTURE_BAR_ENABLED, false)) flags.add(FLAG_HOME)
    }

    internal fun commandFor(flags: Set<String>): String =
        if (flags.isEmpty()) {
            "cmd statusbar send-disable-flag none"
        } else {
            "cmd statusbar send-disable-flag ${flags.joinToString(" ")}"
        }

    private val iconFlags = setOf(FLAG_SYSTEM_ICONS, FLAG_NOTIFICATION_ICONS, FLAG_CLOCK)

    internal fun commandForWakeReplay(flags: Set<String>, visible: Set<String>): String {
        // Only a positively observed and currently requested icon flag is temporarily removed.
        // The second command runs immediately, even if the first fails.
        val replay = flags intersect visible intersect iconFlags
        return if (replay.isEmpty()) commandFor(flags)
        else "${commandFor(flags - replay)}; ${commandFor(flags)}"
    }

    /** Avoid inspecting SystemUI at wake if none of our current requests hides its icons. */
    fun hasIconHidingRequests(context: Context): Boolean = synchronized(stateLock) {
        val flags = mutableSetOf<String>()
        disableRequests.values.forEach { flags.addAll(it) }
        addPersistentFlags(context, flags)
        flags.any { it in iconFlags }
    }

    internal fun toPrimaryMask(flags: Set<String>): Int =
        flags.fold(StatusBarServiceController.DISABLE_NONE) { mask, flag ->
            mask or
                when (flag) {
                    FLAG_STATUSBAR_EXPANSION -> StatusBarServiceController.DISABLE_EXPAND
                    FLAG_NOTIFICATION_ICONS -> StatusBarServiceController.DISABLE_NOTIFICATION_ICONS
                    FLAG_NOTIFICATION_PEEK -> StatusBarServiceController.DISABLE_NOTIFICATION_ALERTS
                    FLAG_SYSTEM_ICONS -> StatusBarServiceController.DISABLE_SYSTEM_INFO
                    FLAG_HOME -> StatusBarServiceController.DISABLE_HOME
                    FLAG_CLOCK -> StatusBarServiceController.DISABLE_CLOCK
                    FLAG_RECENTS -> StatusBarServiceController.DISABLE_RECENT
                    FLAG_SEARCH -> StatusBarServiceController.DISABLE_SEARCH
                    else -> StatusBarServiceController.DISABLE_NONE
                }
        }

    internal fun toSecondaryMask(flags: Set<String>): Int =
        flags.fold(StatusBarServiceController.DISABLE2_NONE) { mask, flag ->
            mask or
                if (flag == FLAG_QUICK_SETTINGS) {
                    StatusBarServiceController.DISABLE2_QUICK_SETTINGS
                } else {
                    StatusBarServiceController.DISABLE2_NONE
                }
        }

    fun update(context: Context) {
        val appContext = context.applicationContext ?: context
        val isMainThread = runCatching { Looper.myLooper() == Looper.getMainLooper() }.getOrDefault(false)
        if (isMainThread) {
            val schedule =
                synchronized(stateLock) {
                    if (dispatchScheduled) {
                        false
                    } else {
                        dispatchScheduled = true
                        true
                    }
                }
            if (!schedule) return
            dispatchExecutor.execute { applySynchronized(appContext, force = false) }
        } else {
            applySynchronized(appContext, force = false)
        }
    }

    private fun applySynchronized(
        context: Context,
        force: Boolean,
        stillEligible: () -> Boolean = { true },
        visibleIconFlags: Set<String> = emptySet(),
    ) {
        synchronized(ipcLock) {
            if (!stillEligible()) return
            val allFlags: MutableSet<String>
            val shouldReconcile: Boolean
            val prevFlags: Set<String>?
            val prevTransport: Transport?
            val dispatchEpoch: Int
            synchronized(stateLock) {
                dispatchScheduled = false
                allFlags = mutableSetOf()
                disableRequests.values.forEach { allFlags.addAll(it) }
                addPersistentFlags(context, flags = allFlags)
                shouldReconcile = reconcilePending
                prevFlags = lastAppliedFlags
                prevTransport = activeTransport
                dispatchEpoch = stateEpoch
            }

            if (allFlags.isEmpty() && !shouldReconcile && (prevFlags == null || prevFlags.isEmpty())) return

            if (!ShellUtils.hasPermission(context)) {
                return
            }

            val canUseBinder = canUseShizukuBinder(context)
            val preferredTransport = if (canUseBinder) Transport.BINDER else Transport.SHELL

            if (!shouldDispatchFlags(allFlags, prevFlags, shouldReconcile, force, prevTransport != preferredTransport)) return

            if (!stillEligible()) return
            // AOSP only dispatches changed _aggregate_ masks. If SystemUI visibly failed to
            // honor our unchanged shell mask, replay just those observed icon flags once.
            val replay = if (force && !shouldReconcile && allFlags == prevFlags &&
                preferredTransport == Transport.SHELL && prevTransport == Transport.SHELL
            ) visibleIconFlags else emptySet()
            val usedTransport = dispatchFlags(
                context, allFlags, prevTransport, canUseBinder, force = force || shouldReconcile,
                visibleIconFlags = replay,
            )
            synchronized(stateLock) {
                if (dispatchEpoch == stateEpoch) {
                    activeTransport = usedTransport
                    lastAppliedFlags = allFlags.toSet()
                    reconcilePending = false
                    hasDispatchedNonEmpty = allFlags.isNotEmpty()
                }
            }
        }
    }

    internal fun shouldHidePersistentSystemIcons(enabled: Boolean, lockedOnly: Boolean, locked: Boolean): Boolean =
        enabled && (!lockedOnly || locked)

    internal fun shouldDispatchFlags(
        flags: Set<String>,
        previous: Set<String>?,
        reconcile: Boolean,
        force: Boolean,
        transportChanged: Boolean,
    ): Boolean =
        if (flags.isEmpty() && !reconcile && previous.isNullOrEmpty()) false
        else force || reconcile || flags != previous || transportChanged

    private fun canUseShizukuBinder(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R &&
            !ShellUtils.isRootEnabled(context) &&
            ShellUtils.usesShizukuBinder(context) &&
            ShizukuUtils.hasPermission()

    private fun dispatchFlags(
        context: Context,
        flags: Set<String>,
        prevTransport: Transport?,
        useShizukuBinder: Boolean,
        force: Boolean,
        visibleIconFlags: Set<String> = emptySet(),
    ): Transport {
        if (useShizukuBinder &&
            StatusBarServiceController.applyMasks(
                primaryMask = toPrimaryMask(flags),
                secondaryMask = toSecondaryMask(flags),
                force = force,
            )
        ) {
            if (prevTransport == Transport.SHELL || !shellTokenClearedThisProcess) {
                shellTokenClearedThisProcess = true
                ShellUtils.runCommand(
                    context,
                    commandFor(emptySet()),
                    featureName = context.getString(R.string.feat_statusbar_icons_title),
                    notifyOnError = false,
                )
            }
            return Transport.BINDER
        }

        if (prevTransport == Transport.BINDER || StatusBarServiceController.hasActiveMasks()) {
            val cleared =
                StatusBarServiceController.applyMasks(
                    StatusBarServiceController.DISABLE_NONE,
                    StatusBarServiceController.DISABLE2_NONE,
                    force = true,
                )
            if (!cleared) {
                Log.w(TAG, "Unable to clear Shizuku binder disable token before shell fallback; will reconcile on reconnect")
            }
        }

        ShellUtils.runCommand(
            context,
            commandForWakeReplay(flags, visibleIconFlags),
            featureName = context.getString(R.string.feat_statusbar_icons_title),
            notifyOnError = false,
        )
        return Transport.SHELL
    }

    private fun markReconcileNeeded() {
        StatusBarServiceController.invalidate()
        synchronized(stateLock) {
            stateEpoch++
            if (hasDispatchedNonEmpty || activeTransport != null) {
                reconcilePending = true
            }
            lastAppliedFlags = null
        }
    }

    fun onShizukuBinderDead() {
        markReconcileNeeded()
    }

    fun onShizukuBinderReceived(context: Context) {
        markReconcileNeeded()
        val appContext = context.applicationContext ?: context
        if (ShellUtils.hasPermission(appContext)) {
            update(appContext)
        }
    }

    /** Re-send the current union once. If unchanged and a native icon is still visible,
     * replay that requested icon flag without clearing unrelated requests.
     */
    fun reassertFlags(context: Context, visibleIconFlags: Set<String>, stillEligible: () -> Boolean) {
        val appContext = context.applicationContext ?: context
        dispatchExecutor.execute {
            applySynchronized(appContext, force = true, stillEligible = stillEligible, visibleIconFlags = visibleIconFlags)
        }
    }

    // --- Action Commands ---

    /**
     * Open the notifications panel.
     */
    fun expandNotifications(context: Context) {
        ShellUtils.runCommand(
            context,
            "cmd statusbar expand-notifications",
            featureName = context.getString(R.string.action_expand_notifications),
        )
    }

    /**
     * Open the notifications panel and expand quick settings if present.
     */
    fun expandSettings(context: Context) {
        ShellUtils.runCommand(
            context,
            "cmd statusbar expand-settings",
            featureName = context.getString(R.string.action_expand_settings),
        )
    }

    /**
     * Collapse the notifications and settings panel.
     */
    fun collapse(context: Context) {
        ShellUtils.runCommand(
            context,
            "cmd statusbar collapse",
            featureName = context.getString(R.string.action_collapse_status_bar),
        )
    }
}
