package pl.nes0x.nesland.compatibility

import android.content.Context

/** Last local recovery outcome only. No package names, user content or service lists are stored. */
internal enum class CompatibilityRecoveryStatus {
    WAITING, REQUESTED, CONNECTED, PERMISSION_UNAVAILABLE, CONFLICT, WRITE_FAILED, UNCONFIRMED, STOPPED;

    companion object {
        private const val PREFS = "nesland_compatibility_recovery_status"
        private const val KEY = "status"
        fun read(context: Context): CompatibilityRecoveryStatus? =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
                ?.let { name -> entries.firstOrNull { it.name == name } }
        fun record(context: Context, status: CompatibilityRecoveryStatus) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, status.name).apply()
        }
    }
}
