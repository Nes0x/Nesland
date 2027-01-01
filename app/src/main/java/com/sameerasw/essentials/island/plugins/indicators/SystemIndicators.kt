package com.sameerasw.essentials.island.plugins.indicators

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.NfcManager
import android.os.PowerManager
import android.os.Process
import android.os.UserManager
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.domain.model.NfcTap
import com.sameerasw.essentials.island.islandTextContext
import com.sameerasw.essentials.island.model.CompactCell
import com.sameerasw.essentials.island.model.CompactPlacement
import com.sameerasw.essentials.island.model.InteractionOverrides
import com.sameerasw.essentials.island.model.IslandItem
import com.sameerasw.essentials.island.model.IslandPriority
import com.sameerasw.essentials.island.model.LineContent
import com.sameerasw.essentials.island.model.PluginRequest
import com.sameerasw.essentials.island.plugins.BaseIslandPlugin
import com.sameerasw.essentials.island.ui.components.IslandIcon
import com.sameerasw.essentials.island.ui.components.islandAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.nes0x.nesland.R

internal enum class SystemIndicatorSpec(val id: String, val priority: Int, val icon: Int, val label: Int) {
    NFC("nfc", IslandPriority.NFC, R.drawable.rounded_nfc_24, R.string.island_nfc_active),
    OTHER_PROFILE("other_profile", IslandPriority.OTHER_PROFILE, R.drawable.rounded_business_center_24, R.string.island_show_other_profile_title);

    fun item(context: Context, interactions: InteractionOverrides = InteractionOverrides.Default, onOpen: (() -> Unit)? = null) =
        IslandItem(
            key = id,
            priorityGroup = id,
            priority = priority,
            placement = CompactPlacement.Dynamic,
            compact = listOf(CompactCell("$id.icon") { IslandIcon(icon, tint = islandAccent()) }),
            line = LineContent(
                icon = { IslandIcon(icon, tint = islandAccent()) },
                start = context.islandTextContext().getString(label),
                end = "",
                condensed = true,
            ),
            interactions = interactions,
            onOpen = onOpen,
        )
}

/** Register only while opted in. Broadcasts invalidate state, their payload never controls the icon. */
internal abstract class SystemIndicator(
    private val spec: SystemIndicatorSpec,
    preference: String,
    private val filter: IntentFilter,
) : BaseIslandPlugin() {
    final override val id = spec.id
    override val settingKeys = setOf(preference)
    private var registered = false
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action?.let(filter::hasAction) == true) refresh()
        }
    }

    protected abstract fun enabled(): Boolean
    protected abstract fun update()
    protected open fun cancel() {}

    final override fun refresh() {
        if (ctx == null) return
        if (!enabled()) {
            onStop()
            publish(null)
            return
        }
        if (!registered) {
            // The NFC service can run under a privileged UID separate from the system server.
            registered = runCatching {
                ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
            }.isSuccess
        }
        update()
    }

    final override fun onStop() {
        cancel()
        if (registered) runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    protected fun show(
        interactions: InteractionOverrides = InteractionOverrides.Default,
        onOpen: (() -> Unit)? = null,
    ) {
        publish(spec.item(context, interactions, onOpen))
    }
}

internal class NfcPlugin : SystemIndicator(
    SystemIndicatorSpec.NFC, SettingsRepository.KEY_ISLAND_SHOW_NFC, IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED),
) {
    override val settingKeys = super.settingKeys + NfcTap.KEY
    private var action: Job? = null

    companion object {
        private val disableFailure = MutableStateFlow(false)
        val lastDisableFailed = disableFailure.asStateFlow()
    }

    override fun enabled() = settings.isIslandShowNfcEnabled()

    override fun cancel() {
        disableFailure.value = false
        action?.cancel()
        action = null
    }

    private fun active() = runCatching {
        context.getSystemService(NfcManager::class.java)?.defaultAdapter?.isEnabled
    }.getOrNull()

    override fun update() {
        if (active() != true) {
            disableFailure.value = false
            return publish(null)
        }
        if (settings.nfcTap() != NfcTap.DISABLE) cancel()
        val owner = ctx ?: return
        val interactions = when (settings.nfcTap()) {
            NfcTap.SETTINGS -> InteractionOverrides(openOnTap = true)
            NfcTap.DISABLE -> InteractionOverrides(
                directTapOnly = true,
                onTap = {
                    if (ctx === owner) disable()
                    true
                },
                onLineTap = {
                    if (ctx === owner) {
                        disable()
                        owner.request(PluginRequest.Collapse(id))
                    }
                    true
                },
            )
        }
        // Holds and general open commands always keep the safe settings route.
        show(interactions) {
            if (ctx === owner && enabled() && !owner.isContentSuppressed()) openSettings()
        }
    }

    override fun onSuppressionChanged(suppressed: Boolean) {
        if (suppressed) action?.cancel()
    }

    private fun unlocked() = context.getSystemService(KeyguardManager::class.java)?.let {
        !it.isKeyguardLocked && !it.isDeviceLocked
    } == true && context.getSystemService(PowerManager::class.java)?.isInteractive == true

    private fun disable() {
        val owner = ctx ?: return
        if (action?.isActive == true || !enabled() || owner.isContentSuppressed()) return
        if (settings.nfcTap() != NfcTap.DISABLE) return
        if (!unlocked()) return explain(R.string.nfc_unlock)
        disableFailure.value = false
        action = owner.scope.launch {
            val result = withContext(Dispatchers.IO) {
                if (!NfcDisableController.hasAccess(owner.service)) return@withContext R.string.nfc_access_missing
                val result = NfcDisableController.disable(owner.service) {
                    withContext(Dispatchers.Main.immediate) {
                        ctx === owner && !owner.isContentSuppressed() && unlocked() && enabled() &&
                            settings.nfcTap() == NfcTap.DISABLE
                    }
                }
                when (result) {
                    NfcDisableResult.Disabled, NfcDisableResult.Cancelled -> null
                    NfcDisableResult.Failed -> R.string.nfc_disable_failed
                }
            }
            if (ctx !== owner || !enabled() || owner.isContentSuppressed() || !unlocked()) return@launch
            update()
            if (result != null && settings.nfcTap() == NfcTap.DISABLE) {
                disableFailure.value = result == R.string.nfc_disable_failed
                explain(result)
                openSettings()
            }
        }
    }

    private fun explain(message: Int) {
        Toast.makeText(context, context.islandTextContext().getString(message), Toast.LENGTH_LONG).show()
    }

    private fun openSettings() {
        for (action in listOf(Settings.ACTION_NFC_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS)) {
            if (runCatching { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
        }
        explain(R.string.nfc_settings_missing)
    }
}

/** A foreground package name alone cannot distinguish personal and work copies of the same app. */
internal object OtherProfileLookup {
    fun matches(context: Context, packageName: String): Boolean {
        val apps = context.getSystemService(LauncherApps::class.java) ?: return false
        val users = context.getSystemService(UserManager::class.java) ?: return false
        val own = Process.myUserHandle()
        val others = users.userProfiles.filter { it != own }
        if (others.isEmpty()) return false
        try {
            context.packageManager.getApplicationInfo(packageName, 0)
            return false
        } catch (_: PackageManager.NameNotFoundException) {
            // Only a missing local package can be attributed to another profile.
        }
        return others.any { profile ->
            !users.isQuietModeEnabled(profile) && users.isUserUnlocked(profile) &&
                apps.isPackageEnabled(packageName, profile)
        }
    }
}

internal class OtherProfilePlugin(private val foreground: () -> String?) : SystemIndicator(
    SystemIndicatorSpec.OTHER_PROFILE, SettingsRepository.KEY_ISLAND_SHOW_OTHER_PROFILE, IntentFilter().apply {
        addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
        addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
        addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
        addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
        addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
    },
) {
    private var lookup: Job? = null
    override fun enabled() = settings.isIslandShowOtherProfileEnabled()

    override fun cancel() {
        lookup?.cancel()
        lookup = null
    }

    private fun unlocked() = context.getSystemService(PowerManager::class.java)?.isInteractive == true &&
        context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false

    override fun update() {
        cancel()
        publish(null)
        val pkg = foreground()?.takeIf { it.isNotBlank() } ?: return
        if (!unlocked()) return
        lookup = ctx?.scope?.launch {
            val matches = withContext(Dispatchers.IO) {
                runCatching { OtherProfileLookup.matches(context, pkg) }.getOrDefault(false)
            }
            if (matches && foreground() == pkg && unlocked() && enabled()) show()
        }
    }
}
