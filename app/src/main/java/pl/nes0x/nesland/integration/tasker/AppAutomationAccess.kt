package pl.nes0x.nesland.integration.tasker

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Separate, explicitly granted capability for changing/reading application settings.
 * The Island API token is deliberately not accepted here. Revocation invalidates saved blocks.
 */
object AppAutomationAccess {
    private const val PREFS = "nesland_app_automation"
    private const val ENABLED = "enabled"
    private const val TOKEN = "token"
    private val random = SecureRandom()

    private fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = preferences(context).getBoolean(ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        val changed = synchronized(this) {
            val prefs = preferences(context)
            if (prefs.getBoolean(ENABLED, false) == enabled) false
            else {
                // Start every grant without a saved token. An explicit editor save issues it.
                check(prefs.edit().putBoolean(ENABLED, enabled).remove(TOKEN).commit())
                AppTaskerProtocol.resetEvents()
                true
            }
        }
        if (changed) AppAutomationObserver.configure(context)
    }

    /** Called only by the approved host editor after a visible user grant. */
    @Synchronized
    internal fun tokenForEditor(context: Context): String {
        check(isEnabled(context))
        val prefs = preferences(context)
        prefs.getString(TOKEN, null)?.takeIf(String::isNotEmpty)?.let { return it }
        val value = Base64.encodeToString(
            ByteArray(32).also(random::nextBytes),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        check(prefs.edit().putString(TOKEN, value).commit())
        return value
    }

    @Synchronized
    internal fun <T> authorized(context: Context, presented: String?, onUnauthorized: () -> Nothing, block: () -> T): T {
        val expected = preferences(context).getString(TOKEN, null)
        if (!isEnabled(context) || expected.isNullOrBlank() || !tokensMatch(expected, presented)) onUnauthorized()
        return block()
    }

    internal fun tokensMatch(expected: String, presented: String?): Boolean =
        presented != null && presented.length <= 256 && MessageDigest.isEqual(
            expected.toByteArray(StandardCharsets.UTF_8),
            presented.toByteArray(StandardCharsets.UTF_8),
        )
}
