package com.sameerasw.essentials.island.model

/** Default source visibility, independent of lock, app and presentation rules. */
enum class BatteryDisplayMode(val wire: String) {
    Always("always"),
    Charging("charging"),
    Low("low"),
    ChargingOrLow("charging_or_low"),
    PowerSaving("power_saving"),
    AlertsOnly("alerts_only");

    val usesLowLevel get() = this == Low || this == ChargingOrLow

    fun shows(level: Int, lowLevel: Int, plugged: Boolean = false, powerSaving: Boolean = false): Boolean {
        if (level !in 0..100) return false
        return when (this) {
            Always -> true
            Charging -> plugged
            Low -> level <= lowLevel
            ChargingOrLow -> plugged || level <= lowLevel
            PowerSaving -> powerSaving
            AlertsOnly -> false
        }
    }

    companion object {
        val deviceModes = listOf(Always, Low, AlertsOnly)

        fun resolve(wire: String?, legacyOnlyLow: Boolean, devices: Boolean = false): BatteryDisplayMode =
            (if (devices) deviceModes else entries).firstOrNull { it.wire == wire }
                ?: if (legacyOnlyLow) Low else Always
    }
}

/** Events are independent from persistent display modes; no polling is necessary. */
enum class BatteryAlert { Charging, Low, Critical, Saver }

enum class BatteryAlertMode(val wire: String) {
    Off("off"),
    All("all"),
    Charging("charging"),
    Low("low"),
    ChargingOrLow("charging_or_low"),
    PowerSaving("power_saving");

    fun includes(event: BatteryAlert) = when (this) {
        Off -> false
        All -> true
        Charging -> event == BatteryAlert.Charging
        Low -> event == BatteryAlert.Low || event == BatteryAlert.Critical
        ChargingOrLow -> event != BatteryAlert.Saver
        PowerSaving -> event == BatteryAlert.Saver
    }

    companion object {
        fun resolve(wire: String?, legacyEnabled: Boolean) =
            entries.firstOrNull { it.wire == wire } ?: if (legacyEnabled) All else Off
    }
}
