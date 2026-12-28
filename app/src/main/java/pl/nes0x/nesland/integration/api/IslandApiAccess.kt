package pl.nes0x.nesland.integration.api

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.core.content.edit
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

/** Private credentials and permissions for the Island automation API. */
object IslandApiAccess {
    private const val PREFS = "nesland_island_api"
    private const val LEGACY_PREFS = "nesland_card_api"
    private val random = SecureRandom()

    @Synchronized
    private fun preferences(context: Context): SharedPreferences {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Keep the user's local access key, not the retired public event action.
        if (!prefs.getBoolean("initialized", false)) {
            val old = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            val edit = prefs.edit()
            if (!prefs.contains("token")) {
                old.getString("token", null)?.takeIf(String::isNotBlank)?.let { edit.putString("token", it) }
            }
            if (!prefs.contains("allow_open") && old.contains("allow_open")) {
                edit.putBoolean("allow_open", old.getBoolean("allow_open", false))
            }
            check(edit.putBoolean("initialized", true).commit()) { "Could not initialize Island API settings" }
        }
        return prefs
    }

    /** Read an already-provisioned key for explicitly reviewed private migration exports.
     *  Unlike token(), this never creates a key, migrates preferences or grants access.
     */
    @Synchronized
    internal fun existingToken(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = prefs.getString("token", null)?.takeIf(String::isNotBlank)
        if (current != null) return current
        if (prefs.contains("token") || prefs.getBoolean("initialized", false)) return null
        return context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            .getString("token", null)?.takeIf(String::isNotBlank)
    }

    @Synchronized
    fun token(context: Context): String {
        val prefs = preferences(context)
        prefs.getString("token", null)?.takeIf(String::isNotBlank)?.let { return it }
        val generated = Base64.encodeToString(ByteArray(32).also(random::nextBytes), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        check(prefs.edit().putString("token", generated).commit()) { "Could not persist Island API access key" }
        return generated
    }

    fun isAuthorized(context: Context, presented: String?): Boolean {
        if (presented != null && presented.length > 256) return false
        val expected = token(context).toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(expected, presented.orEmpty().toByteArray(StandardCharsets.UTF_8))
    }

    fun allowOpen(context: Context): Boolean = preferences(context).getBoolean("allow_open", false)

    fun setAllowOpen(context: Context, enabled: Boolean) = preferences(context).edit { putBoolean("allow_open", enabled) }
}
