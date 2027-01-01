package com.sameerasw.essentials.island.plugins.timebattery

import com.sameerasw.essentials.island.state.IslandStillness
import com.sameerasw.essentials.island.ui.components.islandAccent

import com.sameerasw.essentials.island.ui.islandTextColor
import com.sameerasw.essentials.island.ui.IslandTextStyles
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import com.sameerasw.essentials.island.IslandTimeFormat
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.AlarmClock
import android.os.PowerManager
import android.text.format.DateFormat
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.utils.ClockLauncher
import com.sameerasw.essentials.island.model.BatteryAlert
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.InteractionOverrides
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.model.OutlineEffect
import com.sameerasw.essentials.island.model.PluginRequest
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.ui.components.BatteryGlyph
import com.sameerasw.essentials.island.ui.components.BatteryRing
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.RollingText
import java.text.SimpleDateFormat
import java.util.Date
import com.sameerasw.essentials.island.islandLocale

class TimeBatteryPlugin : BaseIslandPlugin() {
    override val id = "time_battery"

    override val settingKeys = setOf(
        SettingsRepository.KEY_ISLAND_SHOW_TIME_BATTERY,
        SettingsRepository.KEY_ISLAND_TIME_SHOW_SECONDS,
        SettingsRepository.KEY_ISLAND_TIME_FORMAT,
        SettingsRepository.KEY_ISLAND_TIME_PERIOD,
        SettingsRepository.KEY_ISLAND_TIME_LEADING_ZERO,
        SettingsRepository.KEY_ISLAND_TIME_DAY_SUFFIX,
        SettingsRepository.KEY_ISLAND_TIME_TAP_OPENS_CLOCK,
        SettingsRepository.KEY_ISLAND_TIME_CHIP,
        SettingsRepository.KEY_ISLAND_SHOW_BATTERY,
        SettingsRepository.KEY_ISLAND_BATTERY_STYLE,
        SettingsRepository.KEY_ISLAND_BATTERY_PERCENTAGE,
        SettingsRepository.KEY_ISLAND_BATTERY_PERCENTAGE_CONDITIONAL,
        SettingsRepository.KEY_ISLAND_BATTERY_STATUS_ICON,
        SettingsRepository.KEY_ISLAND_BATTERY_ONLY_LOW,
        SettingsRepository.KEY_ISLAND_BATTERY_DISPLAY_MODE,
        SettingsRepository.KEY_ISLAND_BATTERY_ALERT_MODE,
        SettingsRepository.KEY_ISLAND_BATTERY_VISIBILITY_LEVEL,
        SettingsRepository.KEY_ISLAND_BATTERY_ICON_CONDITIONAL,
        SettingsRepository.KEY_ISLAND_BATTERY_PEEK_ALERTS,
        SettingsRepository.KEY_DUO_BATTERY_LOW_LEVEL,
        SettingsRepository.KEY_DUO_BATTERY_CRITICAL_LEVEL,
        SettingsRepository.KEY_DUO_BATTERY_CHARGING_COLOR_ENABLED,
        SettingsRepository.KEY_DUO_BATTERY_CHARGING_COLOR,
        SettingsRepository.KEY_DUO_BATTERY_POWER_SAVE_COLOR_ENABLED,
        SettingsRepository.KEY_DUO_BATTERY_POWER_SAVE_COLOR,
        SettingsRepository.KEY_DUO_BATTERY_LOW_COLOR_ENABLED,
        SettingsRepository.KEY_ISLAND_BATTERY_IDLE_COLOR_ENABLED,
        SettingsRepository.KEY_ISLAND_BATTERY_IDLE_COLOR,
        SettingsRepository.KEY_DUO_BATTERY_LOW_COLOR,
        SettingsRepository.KEY_DUO_BATTERY_CRITICAL_COLOR_ENABLED,
        SettingsRepository.KEY_DUO_BATTERY_CRITICAL_COLOR,
    )

    private var time = ""
    private var day = ""
    private var level = -1
    private var charging = false
    private var shielded = false
    private var powerSave = false
    private var registered = false
    private var peekUntil = 0L
    private var peekReason: BatteryAlert? = null
    private val endPeek = Runnable {
        peekReason = null
        peekUntil = 0L
        render()
    }
    private var effect: OutlineEffect? = null
    private val endEffect = Runnable {
        effect = null
        render()
    }

    private val clockTick = object : Runnable {
        override fun run() {
            readTime()
            render()
            scheduleClockTick()
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val wasKnown = level in 0..100
                    val wasPlugged = charging || shielded
                    val previousSeverity = severity()
                    readBattery(intent)
                    if (wasKnown && (charging || shielded) && !wasPlugged && level in 0..100) {
                        if (settings.getBoolean(SettingsRepository.KEY_ISLAND_BATTERY_CHARGING_ANIM, false)) {
                            playEffect(OutlineEffect(chargingOutlineColor(settings), OutlineEffect.Style.Trace, shadow = true), BatteryAlert.Charging)
                        }
                        peek(BatteryAlert.Charging)
                        return
                    }
                    val plugged = charging || shielded
                    val severity = severity()
                    if (wasKnown && !plugged && level in 0..100 && severity > previousSeverity) {
                        if (severity == 2 && settings.getBoolean(SettingsRepository.KEY_ISLAND_BATTERY_CRITICAL_ANIM, false)) {
                            playEffect(OutlineEffect(criticalOutlineColor(settings), OutlineEffect.Style.Pulse, shadow = true), BatteryAlert.Critical)
                        }
                        peek(if (severity == 2) BatteryAlert.Critical else BatteryAlert.Low)
                        return
                    }
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    val wasKnown = level in 0..100
                    val wasSaving = powerSave
                    readBattery(null)
                    if (wasKnown && powerSave && !wasSaving && level in 0..100) {
                        peek(BatteryAlert.Saver)
                        return
                    }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    ctx?.mainHandler?.removeCallbacks(clockTick)
                    return
                }
                Intent.ACTION_SCREEN_ON -> {
                    readTime()
                    scheduleClockTick()
                }
                else -> readTime()
            }
            render()
        }
    }

    override fun onStart() {
        // Establish the initial state before the sticky broadcast: service startup is not a new charging event.
        readBattery(null)
        context.registerReceiver(
            receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
        )
        registered = true
        scheduleClockTick()
    }

    override fun onStop() {
        ctx?.mainHandler?.removeCallbacks(endPeek)
        ctx?.mainHandler?.removeCallbacks(endEffect)
        effect = null
        peekReason = null
        peekUntil = 0L
        ctx?.mainHandler?.removeCallbacks(clockTick)
        if (registered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            registered = false
        }
    }

    override fun refresh() {
        ctx ?: return
        readTime()
        readBattery(null)
        render()
        scheduleClockTick()
    }

    private fun scheduleClockTick() {
        val handler = ctx?.mainHandler ?: return
        handler.removeCallbacks(clockTick)
        if (!registered || !settings.isIslandShowTimeBatteryEnabled()) return
        val now = System.currentTimeMillis()
        handler.postDelayed(clockTick, if (showSeconds()) 1000L - now % 1000L else IslandStillness.msToNextMinute(now))
    }

    private fun showSeconds() = settings.getBoolean(SettingsRepository.KEY_ISLAND_TIME_SHOW_SECONDS, false) && !IslandStillness.isStill

    private fun readTime() {
        time = IslandTimeFormat.format(context, settings, System.currentTimeMillis(), seconds = showSeconds())
        day = if (settings.getBoolean(SettingsRepository.KEY_ISLAND_TIME_DAY_SUFFIX, false)) {
            SimpleDateFormat("EEE", context.islandLocale).format(Date())
        } else {
            ""
        }
    }

    private fun readBattery(intent: Intent?) {
        val status = readBatteryStatus(context, intent) ?: return
        level = status.level
        shielded = status.limited
        charging = status.charging
        powerSave = status.powerSave
    }

    private fun severity(): Int = when {
        level < 0 -> 0
        level <= settings.getDuoBatteryCriticalLevel() -> 2
        level <= settings.getIslandBatteryVisibilityLevel() -> 1
        else -> 0
    }

    private fun playEffect(next: OutlineEffect, reason: BatteryAlert) {
        val handler = ctx?.mainHandler ?: return
        effect = next
        handler.removeCallbacks(endEffect)
        val peeks = settings.isIslandShowBatteryEnabled() && settings.getIslandBatteryAlertMode().includes(reason)
        val duration = if (peeks) {
            settings.getIslandPeekDurationMs()
        } else {
            EFFECT_MIN_MS + settings.getIslandPulseShadowDurationMs().coerceIn(300f, 4000f).toLong()
        }
        handler.postDelayed(endEffect, duration)
    }

    private fun peek(reason: BatteryAlert) {
        val c = ctx ?: return
        if (!settings.isIslandShowBatteryEnabled() || !settings.getIslandBatteryAlertMode().includes(reason)) {
            render()
            return
        }
        val duration = settings.getIslandPeekDurationMs()
        peekReason = reason
        peekUntil = System.currentTimeMillis() + duration
        render()
        c.mainHandler.removeCallbacks(endPeek)
        c.mainHandler.postDelayed(endPeek, duration)
        c.request(PluginRequest.Peek(BATTERY_KEY, duration))
    }

    private fun peekLine(reason: BatteryAlert): Pair<String, Boolean> = when (reason) {
        BatteryAlert.Charging -> context.getString(if (shielded) R.string.island_battery_charge_limited else R.string.island_battery_charging) to shielded
        BatteryAlert.Saver -> context.getString(R.string.island_battery_state_saver) to false
        BatteryAlert.Low -> context.getString(R.string.island_battery_state_low) to false
        BatteryAlert.Critical -> context.getString(R.string.island_battery_state_critical) to false
    }

    private fun render() {
        ctx ?: return
        val showTime = settings.isIslandShowTimeBatteryEnabled()
        val showBatteryItem = settings.isIslandShowBatteryEnabled()
        if (!showTime && !showBatteryItem) {
            publish(emptyList())
            return
        }
        val timeText = time
        val dayText = day
        val batteryLevel = level
        val isCharging = charging
        val isSaving = powerSave
        val isLimited = shielded
        val stateColor = stateColor()
        val displayColor = stateColor ?: idleColor()
        val statusIcon = settings.isIslandBatteryStatusIconEnabled()
        val iconStyle = settings.getIslandBatteryStyle() == SettingsRepository.ISLAND_BATTERY_STYLE_ICON
        val showLevel = settings.isIslandBatteryPercentageEnabled() &&
            (!settings.isIslandBatteryPercentageConditional() || stateColor != null)

        val activeAlert = peekReason?.takeIf {
            System.currentTimeMillis() < peekUntil && settings.getIslandBatteryAlertMode().includes(it) &&
                when (it) {
                    BatteryAlert.Charging -> isCharging || isLimited
                    BatteryAlert.Saver -> isSaving
                    BatteryAlert.Low, BatteryAlert.Critical -> !isCharging && !isLimited && severity() > 0
                }
        }
        val lineReason = activeAlert ?: BatteryAlert.Charging.takeIf { charging || shielded }

        val timeItem = IslandItem(
            key = "time",
            priority = IslandPriority.TIME,
            priorityGroup = "time",
            placement = CompactPlacement.Pinned,
            needsCompanyAtCenter = settings.isIslandBatteryIconConditional(),
            chip = settings.getBoolean(SettingsRepository.KEY_ISLAND_TIME_CHIP, false),
            interactions = if (settings.getBoolean(SettingsRepository.KEY_ISLAND_TIME_TAP_OPENS_CLOCK, false)) {
                InteractionOverrides(onTap = { openClock(); true })
            } else {
                InteractionOverrides.Default
            },
            compact = listOf(
                CompactCell("time", edgePadded = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RollingText(timeText)
                        if (dayText.isNotEmpty()) {
                            Text(
                                dayText,
                                style = IslandTextStyles.compact.copy(fontSize = 8.sp, color = islandTextColor(0.7f)),
                                modifier = Modifier.padding(start = 2.dp),
                            )
                        }
                    }
                },
            ),
        )
        val batteryItem = IslandItem(
            key = BATTERY_KEY,
            priority = IslandPriority.BATTERY,
            inlinePeek = true,
            priorityGroup = "battery",
            placement = CompactPlacement.Pinned,
            outlineAccent = displayColor,
            outlineEffect = effect,
            companionOnly = settings.isIslandBatteryIconConditional() && stateColor == null && activeAlert == null,
            compact = listOf(
                CompactCell("battery") {
                    when {
                        iconStyle -> BatteryGlyph(batteryLevel, displayColor ?: islandAccent(), showLevel = showLevel, charging = isCharging && statusIcon, powerSave = isSaving && statusIcon, limited = isLimited && statusIcon)
                        else -> BatteryRing(batteryLevel, displayColor ?: islandAccent(), showLevel = showLevel, charging = isCharging && statusIcon, powerSave = isSaving && statusIcon, limited = isLimited && statusIcon)
                    }
                },
            ),
            line = lineReason?.let { reason ->
                val (label, showShield) = peekLine(reason)
                LineContent(
                    icon = {
                        when {
                            iconStyle -> BatteryGlyph(batteryLevel, displayColor ?: islandAccent(), showLevel = false, charging = isCharging, powerSave = isSaving, limited = isLimited)
                            else -> BatteryRing(batteryLevel, displayColor ?: islandAccent(), showLevel = false, charging = isCharging, powerSave = isSaving, limited = isLimited)
                        }
                    },
                    start = "$batteryLevel%",
                    end = label,
                    endSlot = if (showShield) {
                        { IslandIcon(R.drawable.rounded_shield_filled_24, size = 18.dp, tint = islandAccent()) }
                    } else {
                        null
                    },
                )
            },
        )
        val mode = settings.getIslandBatteryDisplayMode()
        val showBattery = showBatteryItem && batteryLevel in 0..100 && (
            mode.shows(batteryLevel, settings.getIslandBatteryVisibilityLevel(), isCharging || isLimited, isSaving) ||
                activeAlert != null
            )
        publish(listOfNotNull(timeItem.takeIf { showTime }, batteryItem.takeIf { showBattery }))
    }

    private fun openClock() = ClockLauncher.open(context)

    private fun idleColor(): Color? = batteryIdleColor(settings)

    private fun stateColor(): Color? = batteryStateColor(settings, BatteryStatus(level, charging, shielded, powerSave))

    private companion object {
        const val BATTERY_KEY = "battery"
        const val EFFECT_MIN_MS = 3400L
    }
}
