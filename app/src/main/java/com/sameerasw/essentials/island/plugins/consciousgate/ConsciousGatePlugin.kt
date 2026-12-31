package com.sameerasw.essentials.island.plugins.consciousgate

import android.graphics.Bitmap
import android.os.PowerManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.ExpandedContent
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.plugins.launchPackage
import com.sameerasw.essentials.island.ui.IslandHaptics
import com.sameerasw.essentials.island.ui.IslandTextStyles
import com.sameerasw.essentials.island.ui.components.CameraRow
import com.sameerasw.essentials.island.ui.components.IslandBitmap
import com.sameerasw.essentials.island.plugins.timer.nextCounterTickMs
import com.sameerasw.essentials.island.ui.components.RollingText
import com.sameerasw.essentials.services.tiles.ScreenOffAccessibilityService
import com.sameerasw.essentials.utils.AppIconUtil
import com.sameerasw.essentials.utils.chronometer.timerSeconds
import java.util.Locale
import pl.nes0x.nesland.R
import pl.nes0x.nesland.haptics.IslandHapticTarget

class ConsciousGatePlugin : BaseIslandPlugin() {
    override val id = "conscious_gate"

    override val settingKeys = setOf(
        SettingsRepository.KEY_ISLAND_SHOW_CONSCIOUS_GATE,
        SettingsRepository.KEY_CONSCIOUS_GATE_ENABLED,
    )

    private var cachedPkg: String? = null
    private var cachedIcon: Bitmap? = null
    private var lastHapticSecond = -1L
    private val tick = Runnable { refresh() }

    override fun onStop() {
        ctx?.mainHandler?.removeCallbacks(tick)
        cachedIcon = null
        cachedPkg = null
        lastHapticSecond = -1L
    }

    override fun onSuppressionChanged(suppressed: Boolean) {
        if (suppressed) ctx?.mainHandler?.removeCallbacks(tick) else refresh()
    }

    override fun refresh() {
        val c = ctx ?: return
        c.mainHandler.removeCallbacks(tick)
        val session = if (settings.getBoolean(SettingsRepository.KEY_CONSCIOUS_GATE_ENABLED) &&
            settings.isIslandShowConsciousGateEnabled()
        ) {
            ScreenOffAccessibilityService.instance?.getActiveConsciousGateSession()
        } else {
            null
        }
        val remaining = session?.let {
            (it.durationMillis - (System.currentTimeMillis() - it.startTimeMillis).coerceAtLeast(0L)).coerceAtLeast(0L)
        } ?: 0L
        if (session == null || remaining <= 0L) {
            lastHapticSecond = -1L
            publish(null)
            return
        }

        if (c.isContentSuppressed()) return
        val totalSec = timerSeconds(remaining, countDown = true)
        if (cachedPkg != session.packageName) {
            cachedPkg = session.packageName
            cachedIcon = try {
                AppIconUtil.islandAppIconBitmap(context, session.packageName)
            } catch (_: Exception) {
                null
            }
        }
        val label = context.getString(R.string.conscious_gate_island_wasting_time)
        val pkg = session.packageName

        publish(consciousGateItem(cachedIcon, label, totalSec) {
            if (ctx === c && !c.isContentSuppressed() && cachedPkg == pkg &&
                ScreenOffAccessibilityService.instance?.getActiveConsciousGateSession() == session
            ) launchPackage(context, pkg)
        })

        if (lastHapticSecond != totalSec) {
            lastHapticSecond = totalSec
            val interactive = context.getSystemService(PowerManager::class.java)?.isInteractive != false
            if (interactive && settings.getBoolean(SettingsRepository.KEY_CONSCIOUS_GATE_FEEL_EVERY_SECOND)) {
                IslandHaptics.scrollTick(context, target = IslandHapticTarget.NOTIFICATION)
            }
        }
        c.mainHandler.postDelayed(tick, nextCounterTickMs(remaining, countDown = true))
    }

    companion object {
        const val ITEM_KEY = "conscious_gate"
    }
}

internal fun consciousGateItem(icon: Bitmap?, label: String, seconds: Long, onOpen: (() -> Unit)? = null): IslandItem {
    val timer = String.format(Locale.getDefault(), "%02d:%02d", seconds / 60L, seconds % 60L)
    return IslandItem(
        key = ConsciousGatePlugin.ITEM_KEY,
        priorityGroup = ConsciousGatePlugin.ITEM_KEY,
        priority = IslandPriority.CONSCIOUS_GATE,
        placement = CompactPlacement.Dynamic,
        compact = listOf(
            CompactCell("gate.icon") { IslandBitmap(icon, 20.dp, circle = true) },
            CompactCell("gate.timer", edgePadded = true) { RollingText(timer) },
        ),
        line = LineContent(icon = { IslandBitmap(icon, 24.dp, circle = true) }, start = label, end = timer),
        expanded = ExpandedContent { scope ->
            Column(Modifier.padding(scope.spec.expandedOutset).padding(top = scope.spec.expandedTopPadding, bottom = scope.spec.expandedBottomPadding)) {
                scope.CameraRow(
                    title = label,
                    start = {
                        IslandBitmap(icon, scope.spec.cellSize, circle = true)
                    },
                )
                RollingText(
                    text = timer,
                    style = IslandTextStyles.compact.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = scope.spec.expandedPadding + scope.spec.expandedCorner * 0.35f),
                )
            }
        },
        onOpen = onOpen,
    )
}
