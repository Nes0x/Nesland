package com.sameerasw.essentials.island.plugins.signal

import com.sameerasw.essentials.island.ui.components.islandAccent

import com.sameerasw.essentials.utils.NetworkUtil
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.ui.core.pickers.NetworkType
import kotlinx.coroutines.flow.MutableStateFlow

data class SignalStatus(val wifiLevel: Int?, val mobileLevel: Int, val label: String?)

internal fun resolveDataType(readType: Int, displayType: Int): Int =
    readType.takeUnless { it == TelephonyManager.NETWORK_TYPE_UNKNOWN } ?: displayType

object IslandSignalState {
    val current = MutableStateFlow<SignalStatus?>(null)
}

class SignalPlugin : BaseIslandPlugin() {
    override val id = "signal"

    override val settingKeys = setOf(
        SettingsRepository.KEY_ISLAND_SHOW_NETWORK,
        SettingsRepository.KEY_ISLAND_BRIEF_ENABLED,
        SettingsRepository.KEY_ISLAND_SHOW_SIGNAL,
        SettingsRepository.KEY_ISLAND_SIGNAL_NETWORK_TYPES,
        SettingsRepository.KEY_ISLAND_SIGNAL_SHOW_MODE,
        SettingsRepository.KEY_ISLAND_SIGNAL_WIFI,
        SettingsRepository.KEY_ISLAND_SIGNAL_LOW_ONLY,
    )

    private val connectivity by lazy { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    private val telephony by lazy { context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager }
    private var telephonyCallback: Any? = null
    private var displayInfoCallback: Any? = null
    private var level = 0
    private var overrideType = 0
    private var displayType = TelephonyManager.NETWORK_TYPE_UNKNOWN
    private var airplane = false
    private var observing = false
    private var lastSignal: SignalStatus? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = render()
        override fun onLost(network: Network) = render()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = render()
    }

    private val airplaneReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            airplane = readAirplane()
            if (airplane) {
                overrideType = 0
                displayType = TelephonyManager.NETWORK_TYPE_UNKNOWN
            }
            render()
        }
    }

    private fun startObserving() {
        val c = ctx ?: return
        airplane = readAirplane()
        try {
            connectivity.registerDefaultNetworkCallback(networkCallback, c.mainHandler)
        } catch (_: Exception) {
        }
        try {
            context.registerReceiver(airplaneReceiver, IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED))
        } catch (_: Exception) {
        }
        registerTelephony()
    }

    override fun onStop() {
        if (!observing) return
        observing = false
        lastSignal = null
        try {
            connectivity.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
        try {
            context.unregisterReceiver(airplaneReceiver)
        } catch (_: Exception) {
        }
        unregisterTelephony()
        IslandSignalState.current.value = null
    }

    override fun refresh() {
        val needed = settings.isIslandShowNetworkEnabled() &&
            (settings.isIslandShowSignalEnabled() || settings.isIslandSignalWifiEnabled() || settings.isIslandBriefEnabled())
        if (!needed) {
            onStop()
            publish(null)
            return
        }
        if (!observing) {
            observing = true
            startObserving()
        }
        render()
    }

    private fun registerTelephony() {
        val manager = telephony ?: return
        val c = ctx ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val signalCb = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                        level = signalStrength.level.coerceIn(0, 4)
                        render()
                    }
                }
                manager.registerTelephonyCallback(context.mainExecutor, signalCb)
                telephonyCallback = signalCb
            } catch (_: Exception) {
            }
            try {
                val displayCb = object : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
                    override fun onDisplayInfoChanged(telephonyDisplayInfo: TelephonyDisplayInfo) {
                        overrideType = telephonyDisplayInfo.overrideNetworkType
                        displayType = telephonyDisplayInfo.networkType
                        render()
                    }
                }
                manager.registerTelephonyCallback(context.mainExecutor, displayCb)
                displayInfoCallback = displayCb
            } catch (_: Exception) {
            }
        } else {
            @Suppress("DEPRECATION")
            val listener = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
                    level = signalStrength?.level?.coerceIn(0, 4) ?: 0
                    c.mainHandler.post { render() }
                }

                @Deprecated("Deprecated in Java")
                override fun onDisplayInfoChanged(telephonyDisplayInfo: TelephonyDisplayInfo) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        overrideType = telephonyDisplayInfo.overrideNetworkType
                        displayType = telephonyDisplayInfo.networkType
                        c.mainHandler.post { render() }
                    }
                }
            }
            try {
                @Suppress("DEPRECATION")
                val events = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    PhoneStateListener.LISTEN_SIGNAL_STRENGTHS or PhoneStateListener.LISTEN_DISPLAY_INFO_CHANGED
                } else {
                    PhoneStateListener.LISTEN_SIGNAL_STRENGTHS
                }
                @Suppress("DEPRECATION")
                manager.listen(listener, events)
                telephonyCallback = listener
            } catch (_: Exception) {
                try {
                    @Suppress("DEPRECATION")
                    manager.listen(listener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS)
                    telephonyCallback = listener
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun unregisterTelephony() {
        val manager = telephony
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (telephonyCallback as? TelephonyCallback)?.let { manager?.unregisterTelephonyCallback(it) }
                (displayInfoCallback as? TelephonyCallback)?.let { manager?.unregisterTelephonyCallback(it) }
            } else {
                @Suppress("DEPRECATION")
                (telephonyCallback as? PhoneStateListener)?.let { manager?.listen(it, PhoneStateListener.LISTEN_NONE) }
            }
        } catch (_: Exception) {
        }
        telephonyCallback = null
        displayInfoCallback = null
        overrideType = 0
        displayType = TelephonyManager.NETWORK_TYPE_UNKNOWN
    }

    private fun readAirplane(): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1

    private fun rawDataType(): Int = resolveDataType(readDataType(), displayType)

    private fun readDataType(): Int = try {
        val manager = telephony
        if (manager == null) {
            TelephonyManager.NETWORK_TYPE_UNKNOWN
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            manager.dataNetworkType
        } else {
            @Suppress("DEPRECATION")
            manager.networkType
        }
    } catch (_: Exception) {
        TelephonyManager.NETWORK_TYPE_UNKNOWN
    }

    private fun is5gOverride(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        @Suppress("DEPRECATION")
        val isNsa = overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA ||
            overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE
        val isNrAdvanced = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            overrideType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED
        return isNsa || isNrAdvanced
    }

    private fun modeLabel(type: Int): String? {
        if (is5gOverride()) return "5G"
        return when (type) {
            TelephonyManager.NETWORK_TYPE_NR -> "5G"
            TelephonyManager.NETWORK_TYPE_LTE -> "4G"
            TelephonyManager.NETWORK_TYPE_HSPAP,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_TD_SCDMA,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_EHRPD,
            -> "3G"
            TelephonyManager.NETWORK_TYPE_EDGE -> "E"
            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_GSM,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_IDEN,
            -> "2G"
            else -> null
        }
    }

    private fun category(label: String?): NetworkType = when (label) {
        "5G" -> NetworkType.NETWORK_5G
        "4G" -> NetworkType.NETWORK_4G
        "3G" -> NetworkType.NETWORK_3G
        else -> NetworkType.NETWORK_OTHER
    }

    private fun readLevel(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val live = runCatching { telephony?.signalStrength?.level }.getOrNull()
            if (live != null) level = live.coerceIn(0, 4)
        }
        return level
    }

    private fun render() {
        if (!observing || ctx == null) return
        val active = connectivity.activeNetwork
        val wifi = active?.let { NetworkUtil.underlyingWifi(connectivity) }?.let(::readWifiLevel)
        val mobile = wifi == null && active != null &&
            connectivity.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val showMode = settings.isIslandSignalShowModeEnabled()
        val showMobile = settings.isIslandShowSignalEnabled()
        val compactWifi = wifi.takeIf { settings.isIslandSignalWifiEnabled() }
        val needMobile = active != null && !airplane && compactWifi == null && showMobile
        val label = if (needMobile || (mobile && showMode)) modeLabel(rawDataType()) else null
        val bars = if (mobile || needMobile) readLevel() else 0
        val visibleLabel = label.takeIf { showMode }
        IslandSignalState.current.value = when {
            wifi != null -> SignalStatus(wifi, 0, null)
            mobile -> SignalStatus(null, bars, visibleLabel)
            else -> null
        }

        val signal = when {
            airplane || (!showMobile && !settings.isIslandSignalWifiEnabled()) -> null
            active == null -> {
                lastSignal = null
                publish(offline)
                return
            }
            compactWifi == null && (!showMobile || category(label) !in settings.getIslandSignalNetworkTypes()) -> null
            settings.isIslandSignalLowOnlyEnabled() && (compactWifi ?: bars) > LOW_LEVEL -> null
            else -> SignalStatus(compactWifi, bars, visibleLabel)
        }
        if (signal == lastSignal && items.value.firstOrNull() !== offline) return
        lastSignal = signal
        publish(signal?.let(::signalIslandItem))
    }

    private val offline = IslandItem(
        key = KEY,
        priority = IslandPriority.SIGNAL,
        placement = CompactPlacement.Dynamic,
        compact = listOf(CompactCell("signal.offline") {
            IslandIcon(R.drawable.rounded_android_cell_dual_5_bar_alert_24, size = 18.dp, tint = islandAccent())
        }),
    )

    private fun readWifiLevel(caps: NetworkCapabilities): Int {
        val wifi = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        var rssi: Int? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) rssi = (caps.transportInfo as? WifiInfo)?.rssi
        if (rssi == null || rssi <= -127) {
            @Suppress("DEPRECATION")
            rssi = try {
                wifi?.connectionInfo?.rssi
            } catch (_: Exception) {
                null
            }
        }
        if (rssi == null || rssi <= -127) return 0
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wifi != null) {
            wifi.calculateSignalLevel(rssi).coerceIn(0, 4)
        } else {
            @Suppress("DEPRECATION")
            WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
        }
    }

    companion object {
        const val KEY = "signal"
        private const val LOW_LEVEL = 1
    }
}

internal fun signalIslandItem(signal: SignalStatus) = IslandItem(
    key = SignalPlugin.KEY,
    priorityGroup = SignalPlugin.KEY,
    priority = IslandPriority.SIGNAL,
    placement = CompactPlacement.Dynamic,
    compact = listOf(CompactCell("signal.bars") {
        SignalIndicator(signal.wifiLevel, signal.mobileLevel, islandAccent(), signal.label)
    }),
)
