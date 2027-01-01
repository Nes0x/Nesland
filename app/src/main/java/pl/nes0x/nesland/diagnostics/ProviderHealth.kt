package pl.nes0x.nesland.diagnostics

import android.content.Context
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.remote.KnownProviders
import com.sameerasw.essentials.island.remote.ProviderDiscovery
import com.sameerasw.essentials.island.remote.ProviderTrustStore
import com.sameerasw.island.sdk.IslandIdentity

internal enum class ProviderProblemReason { Unavailable, IdentityUnverified }

/** Local-only metadata. Do not include names, package IDs or pins in copied diagnostics. */
internal class ProviderProblem(
    val packageName: String,
    val label: String,
    val reason: ProviderProblemReason,
    internal val expectedPin: String,
)

internal object ProviderHealth {
    /** Ignore intentionally hidden sources and the integrations replaced by the built-in plugin. */
    fun activePairs(pairs: Map<String, String>, hidden: Set<String>): Map<String, String> =
        pairs.filterKeys { it !in hidden && it !in KnownProviders.hiddenPackages }

    // A failed discovery is not proof of an unavailable add-on. Identity checks still apply.
    fun reason(packageName: String, discovered: Set<String>?, verified: Boolean): ProviderProblemReason? =
        when {
            discovered != null && packageName !in discovered -> ProviderProblemReason.Unavailable
            !verified -> ProviderProblemReason.IdentityUnverified
            else -> null
        }

    fun read(context: Context, trust: ProviderTrustStore): List<ProviderProblem> {
        val pairs = activePairs(trust.trusted(), trust.hiddenFromIsland())
        if (pairs.isEmpty()) return emptyList()
        val discovered = runCatching { ProviderDiscovery.query(context).mapTo(hashSetOf()) { it.packageName } }.getOrNull()
        return pairs.mapNotNull { (pkg, pin) ->
            val failure = reason(pkg, discovered, trust.isVerified(context, pkg)) ?: return@mapNotNull null
            ProviderProblem(pkg, label(context, pkg), failure, pin)
        }.sortedWith(compareBy({ it.label.lowercase() }, { it.packageName }))
    }

    /** Recheck a stale UI snapshot before removing local authorization. Never send IPC to an unverified add-on. */
    fun forget(context: Context, problem: ProviderProblem): Boolean {
        val trust = ProviderTrustStore(SettingsRepository(context))
        val current = read(context, trust).firstOrNull { it.packageName == problem.packageName } ?: return false
        if (current.expectedPin != problem.expectedPin || current.reason != problem.reason) return false
        return trust.disableIfMatches(problem.packageName, problem.expectedPin)
    }

    private fun label(context: Context, pkg: String): String {
        return IslandIdentity.label(context, pkg).takeIf { it.isNotBlank() && it != pkg }
            ?: KnownProviders.all.firstOrNull { it.packageName == pkg }?.let { context.getString(it.nameRes) }
            ?: pkg
    }
}
