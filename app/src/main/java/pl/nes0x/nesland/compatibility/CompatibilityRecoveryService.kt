package pl.nes0x.nesland.compatibility

import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.os.Build
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CancellationException
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import pl.nes0x.nesland.R
import rikka.shizuku.Shizuku

/** A short-lived, explicitly opted-in session. No recovery is attempted after process death. */
class CompatibilityRecoveryService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val changes = Channel<Unit>(Channel.CONFLATED)
    @Volatile private var job: Job? = null
    private val revision = AtomicLong()
    private val listRevision = AtomicLong()
    private fun changed() {
        revision.incrementAndGet()
        changes.trySend(Unit)
    }
    private val serviceChanges = object : ContentObserver(null) {
        override fun onChange(selfChange: Boolean) {
            listRevision.incrementAndGet()
            changed()
        }
    }
    private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> changed() }
    private val binderDeathListener = Shizuku.OnBinderDeadListener {
        job?.cancel()
        if (CompatibilitySettings.read(this).ownAccessibilityDisabled) {
            CompatibilityRecoveryStatus.record(this, CompatibilityRecoveryStatus.PERMISSION_UNAVAILABLE)
        }
        stopSelf()
    }
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { changed() }
    }

    override fun onCreate() {
        super.onCreate()
        active = true
        onDisconnected = ::changed
        getSharedPreferences(CompatibilitySettings.preferencesName, MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(preferenceListener)
        Shizuku.addBinderDeadListener(binderDeathListener)
        ContextCompat.registerReceiver(this, screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            job?.cancel()
            stopSelf()
            return START_NOT_STICKY
        }
        if (job != null) return START_NOT_STICKY
        if (Build.VERSION.SDK_INT < 31) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.compatibility_title), NotificationManager.IMPORTANCE_LOW))
            val settings = PendingIntent.getActivity(this, 0, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), PendingIntent.FLAG_IMMUTABLE)
            val cancel = PendingIntent.getService(this, 1, Intent(this, javaClass).setAction(ACTION_CANCEL), PendingIntent.FLAG_IMMUTABLE)
            val notification = NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.rounded_settings_accessibility_24)
                .setContentTitle(getString(R.string.compatibility_title))
                .setContentText(getString(R.string.compatibility_recovery_notification))
                .setContentIntent(settings)
                .setOngoing(true)
                .addAction(0, getString(R.string.compatibility_cancel_restore), cancel)
                .build()
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification,
                if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        job = scope.launch(Dispatchers.IO) { recover() }
        return START_NOT_STICKY
    }

    private suspend fun recover() {
        var monitor: CompatibilityTaskMonitor? = null
        try {
            val recovery = CompatibilityOwnServiceRecovery
            contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES), false, serviceChanges,
            )
            val before = CompatibilitySettings.read(this)
            val initial = recovery.preflight(this) ?: run {
                CompatibilityRecoveryStatus.record(this, if (recovery.shizukuReady()) CompatibilityRecoveryStatus.CONFLICT else CompatibilityRecoveryStatus.PERMISSION_UNAVAILABLE)
                return
            }
            val taskMonitor = CompatibilityTaskMonitor.open(::changed) ?: run {
                CompatibilityRecoveryStatus.record(this, CompatibilityRecoveryStatus.UNCONFIRMED)
                return
            }
            monitor = taskMonitor
            // A launch event can arrive before the task-stack update. Wait for bounded change signals,
            // not polling, and never suspend without positive task evidence.
            val entry = withTimeoutOrNull(1_200L) {
                var visible = taskMonitor.visiblePackages()
                while (!CompatibilityRecoveryPolicy.requiresSuspension(before, visible)) {
                    if (changes.receiveCatching().getOrNull() == null) return@withTimeoutOrNull null
                    visible = taskMonitor.visiblePackages()
                }
                visible
            } ?: return
            if (!unlocked() || before.ownAccessibilityDisabled ||
                before.manualPaused || !CompatibilityRecoveryPolicy.requiresSuspension(before, entry)
            ) return
            val session = before.copy(ownAccessibilityDisabled = true)
            if (!CompatibilityServiceControl.disableForAutomaticPause {
                    val current = CompatibilitySettings.read(this)
                    scope.isActive && job?.isActive != false && listRevision.get() == 0L &&
                        (current == before || current == session) &&
                        unlocked() && recovery.preflight(this) == initial &&
                        CompatibilityRecoveryPolicy.requiresSuspension(before, taskMonitor.visiblePackages())
                }
            ) return
            CompatibilityRecoveryStatus.record(this, CompatibilityRecoveryStatus.WAITING)
            val own = recovery.own(this)
            var removal: CompatibilityServiceList? = null
            val deadline = android.os.SystemClock.elapsedRealtime() + DISCONNECT_TIMEOUT_MS
            var lastProtected = entry
            changed()
            while (true) {
                val signal = if (removal != null) changes.receiveCatching().getOrNull()
                else withTimeoutOrNull(deadline - android.os.SystemClock.elapsedRealtime()) {
                    changes.receiveCatching().getOrNull()
                }
                if (signal == null) {
                    if (removal == null) CompatibilityRecoveryStatus.record(this, CompatibilityRecoveryStatus.UNCONFIRMED)
                    return
                }
                val observed = revision.get()
                val config = CompatibilitySettings.read(this)
                if (config != session) return
                if (!recovery.shizukuReady()) {
                    CompatibilityRecoveryStatus.record(this, CompatibilityRecoveryStatus.PERMISSION_UNAVAILABLE)
                    return
                }
                val version = listRevision.get()
                val live = recovery.enabledServices(this)
                val status = initial.observedRemoval(live, own.flattenToString(), own.flattenToShortString(),
                    version, CompatibilityServiceControl.isOwnAccessibilityConnected())
                if (status == CompatibilityServiceList.Removal.Waiting && removal == null) continue
                if (status != CompatibilityServiceList.Removal.Confirmed || live == null ||
                    (removal != null && live != removal)
                ) {
                    CompatibilityRecoveryStatus.record(this, CompatibilityRecoveryStatus.CONFLICT)
                    return
                }
                removal = live
                val visible = taskMonitor.visiblePackages()
                val protectedApps = visible.orEmpty().filter { config.apps[it]?.let { policy -> policy.enabled && policy.suspendAccessibility } == true }.toSet()
                if (protectedApps.isNotEmpty()) lastProtected = protectedApps
                if (!unlocked() || !CompatibilityRecoveryPolicy.mayRestore(config, visible)) continue
                delay(CompatibilityRecoveryPolicy.exitDelay(config, lastProtected))
                fun stillValid(): Boolean =
                    scope.isActive && job?.isActive == true && !CompatibilityServiceControl.isOwnAccessibilityConnected() &&
                        CompatibilitySettings.read(this) == session && unlocked() &&
                        CompatibilityRecoveryPolicy.mayAttemptRestore(session, entry, taskMonitor.visiblePackages()) &&
                        revision.get() == observed
                if (!stillValid()) continue
                val result = recovery.restore(this, live, ::stillValid) {
                    scope.isActive && job?.isActive == true && revision.get() == observed
                }
                if (CompatibilitySettings.read(this).ownAccessibilityDisabled) CompatibilityRecoveryStatus.record(this, result)
                return
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (CompatibilitySettings.read(this).ownAccessibilityDisabled) {
                CompatibilityRecoveryStatus.record(this, CompatibilityRecoveryStatus.UNCONFIRMED)
            }
        } finally {
            runCatching { contentResolver.unregisterContentObserver(serviceChanges) }
            if (CompatibilitySettings.read(this).ownAccessibilityDisabled &&
                CompatibilityRecoveryStatus.read(this) == CompatibilityRecoveryStatus.WAITING
            ) CompatibilityRecoveryStatus.record(this, CompatibilityRecoveryStatus.STOPPED)
            withContext(NonCancellable + Dispatchers.IO) { monitor?.close() }
            stopSelf()
        }
    }

    private fun unlocked(): Boolean = getSystemService(PowerManager::class.java).isInteractive &&
        !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    override fun onDestroy() {
        active = false
        onDisconnected = null
        changes.close()
        scope.cancel()
        Shizuku.removeBinderDeadListener(binderDeathListener)
        runCatching { unregisterReceiver(screenReceiver) }
        getSharedPreferences(CompatibilitySettings.preferencesName, MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(preferenceListener)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        // Bound only acknowledgement of disableSelf. Protected apps have no exit timeout.
        private const val DISCONNECT_TIMEOUT_MS = 10_000L
        private const val CHANNEL = "compatibility_recovery"
        private const val NOTIFICATION_ID = 1038
        private const val ACTION_CANCEL = "pl.nes0x.nesland.compatibility.CANCEL_RECOVERY"
        @Volatile internal var active = false
            private set

        @Volatile private var onDisconnected: (() -> Unit)? = null
        internal fun disconnected() { onDisconnected?.invoke() }

        internal fun start(context: Context) {
            runCatching { ContextCompat.startForegroundService(context, Intent(context, CompatibilityRecoveryService::class.java)) }
        }
    }
}
