package com.sameerasw.essentials.island.remote

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.island.sdk.IslandIdentity

class ProviderTrustStore(private val settings: SettingsRepository) {
    private val gson = Gson()
    private val type = object : TypeToken<Map<String, String>>() {}.type

    fun trusted(): Map<String, String> =
        settings.getString(SettingsRepository.KEY_ISLAND_PROVIDERS)
            ?.let { runCatching { gson.fromJson<Map<String, String>>(it, type) }.getOrNull() }
            .orEmpty()

    fun isEnabled(packageName: String): Boolean = packageName in trusted()

    fun isVerified(context: Context, packageName: String): Boolean {
        val pinned = trusted()[packageName] ?: return false
        return fingerprint(context, packageName) == pinned
    }

    fun enable(context: Context, packageName: String, expected: String): Boolean = synchronized(trustLock) {
        val fingerprint = fingerprint(context, packageName) ?: return@synchronized false
        if (fingerprint != expected) return@synchronized false
        save(trusted() + (packageName to fingerprint))
        true
    }

    fun disable(packageName: String) = synchronized(trustLock) { save(trusted() - packageName) }

    /** Do not remove a replacement approval made after a diagnostic snapshot. */
    internal fun disableIfMatches(packageName: String, expected: String): Boolean = synchronized(trustLock) {
        val current = trusted()
        if (current[packageName] != expected) return@synchronized false
        save(current - packageName)
        true
    }

    fun hiddenFromIsland(): Set<String> = packages(SettingsRepository.KEY_ISLAND_PROVIDERS_HIDDEN)

    fun isHiddenFromIsland(packageName: String): Boolean = packageName in hiddenFromIsland()

    fun setHiddenFromIsland(packageName: String, hidden: Boolean) =
        setPackage(SettingsRepository.KEY_ISLAND_PROVIDERS_HIDDEN, packageName, hidden)

    fun launcherOnly(): Set<String> = packages(SettingsRepository.KEY_ISLAND_PROVIDERS_LAUNCHER_ONLY)

    fun setLauncherOnly(packageName: String, on: Boolean) =
        setPackage(SettingsRepository.KEY_ISLAND_PROVIDERS_LAUNCHER_ONLY, packageName, on)

    fun hideWhenLocked(): Set<String> = packages(SettingsRepository.KEY_ISLAND_PROVIDERS_HIDE_LOCKED)

    fun setHideWhenLocked(packageName: String, on: Boolean) =
        setPackage(SettingsRepository.KEY_ISLAND_PROVIDERS_HIDE_LOCKED, packageName, on)

    fun chipped(): Set<String> = packages(SettingsRepository.KEY_ISLAND_PROVIDERS_CHIP)

    fun setChip(packageName: String, on: Boolean) =
        setPackage(SettingsRepository.KEY_ISLAND_PROVIDERS_CHIP, packageName, on)

    fun attachmentsBlocked(): Set<String> = packages(SettingsRepository.KEY_ISLAND_PROVIDERS_ATTACHMENTS_BLOCKED)

    fun setAttachmentsBlocked(packageName: String, blocked: Boolean) =
        setPackage(SettingsRepository.KEY_ISLAND_PROVIDERS_ATTACHMENTS_BLOCKED, packageName, blocked)

    fun showOnUpdate(): Set<String> = settings.getIslandProvidersShowOnUpdate()

    fun setShowOnUpdate(packageName: String, on: Boolean) = settings.setIslandProviderShowOnUpdate(packageName, on)

    private fun packages(key: String): Set<String> =
        settings.getString(key)
            ?.let { runCatching { gson.fromJson<List<String>>(it, object : TypeToken<List<String>>() {}.type) }.getOrNull() }
            .orEmpty()
            .toSet()

    private fun setPackage(key: String, packageName: String, on: Boolean) {
        val next = if (on) packages(key) + packageName else packages(key) - packageName
        settings.putString(key, next.takeIf { it.isNotEmpty() }?.let(gson::toJson))
    }

    private fun save(map: Map<String, String>) =
        settings.putString(SettingsRepository.KEY_ISLAND_PROVIDERS, map.takeIf { it.isNotEmpty() }?.let(gson::toJson))

    private fun fingerprint(context: Context, packageName: String): String? = IslandIdentity.fingerprint(context, packageName)

    private companion object {
        val trustLock = Any()
    }
}
