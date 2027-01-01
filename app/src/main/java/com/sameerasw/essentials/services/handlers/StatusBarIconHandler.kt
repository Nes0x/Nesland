/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Background Services & Receivers
 * File: StatusBarIconHandler.kt
 * Description: Background service component for StatusBarIconHandler.kt.
 */

package com.sameerasw.essentials.services.handlers

import com.sameerasw.essentials.utils.NetworkUtil
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.provider.Settings
import android.telephony.TelephonyManager
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.StatusBarIconRegistry
import com.sameerasw.essentials.ui.core.pickers.NetworkType
import com.sameerasw.essentials.utils.statusBarIntSettingMatches
import com.sameerasw.essentials.utils.updateIconBlacklistSetting
import com.sameerasw.essentials.viewmodels.StatusBarIconViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Cache successful desired blacklists for ordinary network events, but never skip explicit recovery. */
internal class StatusBarBlacklistRefresh {
    private var applied: Set<String>? = null

    fun reconcile(desired: Set<String>, force: Boolean, apply: () -> Boolean) {
        if (!force && desired == applied) return
        applied = if (apply()) desired.toSet() else null
    }
}

/**
 * Handler for dynamic status bar icon management in the background.
 */
class StatusBarIconHandler(
    private val context: Context,
) {
    private val scope = CoroutineScope(Dispatchers.IO.limitedParallelism(1) + Job())
    private var smartDataJob: Job? = null
    private var networkCallbackRegistered = false
    private val networkChanges = Channel<Unit>(Channel.CONFLATED)
    private val preferenceChanges = Channel<Unit>(Channel.CONFLATED)
    private val batteryChanges = Channel<Unit>(Channel.CONFLATED)
    private val blacklistRefresh = StatusBarBlacklistRefresh()
    private val prefs = context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val networkCallback =
        object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                networkChanges.trySend(Unit)
            }

            override fun onLost(network: Network) {
                networkChanges.trySend(Unit)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                networkChanges.trySend(Unit)
            }
        }

    private val batteryReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                batteryChanges.trySend(Unit)
            }
        }

    fun register() {
        scope.launch { for (event in networkChanges) updateForNetworkChange() }
        scope.launch { for (event in preferenceChanges) reconcileAll { true } }
        scope.launch { for (event in batteryChanges) updateBatteryPercentage() }

        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_BATTERY_CHANGED)
            }
        context.registerReceiver(batteryReceiver, filter)

        updateAll()
    }

    fun unregister() {
        scope.cancel()
        observeNetwork(false)
        try {
            context.unregisterReceiver(batteryReceiver)
        } catch (e: Exception) {
        }

        networkChanges.close()
        preferenceChanges.close()
        batteryChanges.close()
    }

    fun updateAll() {
        preferenceChanges.trySend(Unit)
    }

    fun updateAll(stillEligible: () -> Boolean) {
        scope.launch { reconcileAll(stillEligible) }
    }

    private fun reconcileAll(stillEligible: () -> Boolean) {
        if (!stillEligible()) return
        val enabled = iconControlEnabled()
        val smartWifi = enabled && smartWifiEnabled()
        val smartData = enabled && smartDataEnabled()
        observeNetwork(smartWifi || smartData)
        if (!enabled) return

        if (!stillEligible()) return
        updateNetworkIcons(smartWifi, smartData, force = true, stillEligible = stillEligible)
        if (stillEligible()) updateBatteryPercentage()
    }

    private fun iconControlEnabled() =
        prefs.getBoolean(SettingsRepository.KEY_STATUS_BAR_ICON_CONTROL_ENABLED, false)

    private fun smartWifiEnabled() =
        prefs.getBoolean(StatusBarIconViewModel.PREF_SMART_WIFI_ENABLED, false)

    private fun smartDataEnabled() =
        prefs.getBoolean(StatusBarIconViewModel.PREF_SMART_DATA_ENABLED, false)

    private fun updateForNetworkChange() {
        if (!iconControlEnabled()) return
        val smartWifi = smartWifiEnabled()
        val smartData = smartDataEnabled()
        if (!smartWifi && !smartData) return
        updateNetworkIcons(smartWifi, smartData, force = false) { iconControlEnabled() }
    }

    private fun updateNetworkIcons(
        isSmartWiFiEnabled: Boolean,
        isSmartDataEnabled: Boolean,
        force: Boolean,
        stillEligible: () -> Boolean,
    ) {
        // Avoid connectivity and telephony queries when their corresponding rules are inactive.
        val isWifiConnected = isSmartWiFiEnabled && isWifiConnected()
        val networkType = if (isSmartDataEnabled && !isWifiConnected) getCurrentNetworkType()
            else NetworkType.NETWORK_OTHER

        // 2. Load user preferences for all icons
        val visibilities =
            StatusBarIconRegistry.ALL_ICONS
                .associate { icon ->
                    icon.id to prefs.getBoolean(icon.preferencesKey, icon.defaultVisible)
                }.toMutableMap()

        // 3. Apply Smart WiFi logic
        if (isSmartWiFiEnabled) {
            val mobileDataVisible = visibilities["mobile_data"] ?: true
            visibilities["mobile_data"] = mobileDataVisible && !isWifiConnected
        }

        // 4. Apply Smart Data logic
        if (isSmartDataEnabled && !(isSmartWiFiEnabled && isWifiConnected)) {
            val selectedNetworkTypes =
                prefs
                    .getStringSet(
                        StatusBarIconViewModel.PREF_SELECTED_NETWORK_TYPES,
                        setOf(NetworkType.NETWORK_4G.name, NetworkType.NETWORK_5G.name),
                    )?.mapNotNull { name -> NetworkType.entries.firstOrNull { it.name == name } }
                    ?.toSet() ?: emptySet()

            val shouldHideMobileData =
                selectedNetworkTypes.contains(networkType) ||
                    (
                        selectedNetworkTypes.contains(NetworkType.NETWORK_OTHER) &&
                            !setOf(
                                NetworkType.NETWORK_5G,
                                NetworkType.NETWORK_4G,
                                NetworkType.NETWORK_3G,
                            ).contains(networkType)
                    )

            visibilities["mobile_data"] =
                visibilities["mobile_data"] == true &&
                !shouldHideMobileData
        }

        // 5. Update system settings
        val blacklistNames = StatusBarIconRegistry.getBlacklistNames(visibilities)
        if (stillEligible()) {
            blacklistRefresh.reconcile(blacklistNames, force) {
                stillEligible() && updateIconBlacklistSetting(context, blacklistNames, verifyWrite = true)
            }
        }
    }

    private fun updateBatteryPercentage() {
        if (!iconControlEnabled()) return
        val mode = prefs.getInt(StatusBarIconViewModel.PREF_BATTERY_PERCENT_MODE, 0)

        if (mode != 2) return // Only handle "Charging Only" mode here

        val batteryStatus: Intent? =
            IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { ifilter ->
                context.registerReceiver(null, ifilter)
            }
        val status: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging =
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        if (iconControlEnabled() && prefs.getInt(StatusBarIconViewModel.PREF_BATTERY_PERCENT_MODE, 0) == 2) {
            updateSettingsValue("status_bar_show_battery_percent", if (isCharging) 1 else 0)
        }
    }

    private fun updateSettingsValue(
        key: String,
        value: Int,
    ) {
        if (statusBarIntSettingMatches(context, key, value)) return
        try {
            Settings.System.putInt(context.contentResolver, key, value)
        } catch (e: Exception) {
            try {
                if (Settings.Secure.getInt(context.contentResolver, key, -1) != value) {
                    Settings.Secure.putInt(context.contentResolver, key, value)
                }
            } catch (e2: Exception) {
                // Fallback to Shizuku/Root if available (omitted for brevity in service, assuming permissions handled)
            }
        }
    }

    private fun isWifiConnected(): Boolean {
        return try {
            NetworkUtil.isWifiConnected(connectivityManager)
        } catch (e: Exception) {
            false
        }
    }

    private fun getCurrentNetworkType(): NetworkType {
        return try {
            val network = connectivityManager.activeNetwork ?: return NetworkType.NETWORK_OTHER
            val capabilities =
                connectivityManager.getNetworkCapabilities(network)
                    ?: return NetworkType.NETWORK_OTHER

            if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                return NetworkType.NETWORK_OTHER
            }

            val telephonyManager =
                context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            val networkType =
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    telephonyManager.dataNetworkType
                } else {
                    @Suppress("DEPRECATION")
                    telephonyManager.networkType
                }

            when (networkType) {
                TelephonyManager.NETWORK_TYPE_NR -> NetworkType.NETWORK_5G
                TelephonyManager.NETWORK_TYPE_LTE,
                TelephonyManager.NETWORK_TYPE_HSPAP,
                -> NetworkType.NETWORK_4G

                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_UMTS,
                TelephonyManager.NETWORK_TYPE_TD_SCDMA,
                -> NetworkType.NETWORK_3G

                else -> NetworkType.NETWORK_OTHER
            }
        } catch (e: Exception) {
            NetworkType.NETWORK_OTHER
        }
    }

    // Reconciliation runs on the serial IO dispatcher. Unregister can race it on main.
    @Synchronized
    private fun observeNetwork(smartEnabled: Boolean) {
        if (smartEnabled && !scope.isActive) return
        if (smartEnabled && !networkCallbackRegistered) {
            networkCallbackRegistered = runCatching {
                connectivityManager.registerDefaultNetworkCallback(networkCallback)
            }.isSuccess
        } else if (!smartEnabled && networkCallbackRegistered) {
            runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
            networkCallbackRegistered = false
        }
        if (networkCallbackRegistered || !smartEnabled) {
            smartDataJob?.cancel()
            smartDataJob = null
            return
        }
        if (smartDataJob?.isActive == true) return
        smartDataJob = scope.launch {
            while (true) {
                delay(10_000)
                updateForNetworkChange()
            }
        }
    }
}
