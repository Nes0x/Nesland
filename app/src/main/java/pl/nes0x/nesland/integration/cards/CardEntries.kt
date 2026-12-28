package pl.nes0x.nesland.integration.cards

import pl.nes0x.islandkit.cards.configuration.ConfigurationProblem
import pl.nes0x.islandkit.cards.configuration.BriefTapPolicy
import pl.nes0x.nesland.R
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardKinds
import pl.nes0x.islandkit.cards.configuration.EntryLifetime
import pl.nes0x.islandkit.cards.configuration.EntryCapacityExceeded
import pl.nes0x.islandkit.cards.configuration.EntryRules
import pl.nes0x.islandkit.cards.configuration.EntryUpdate
import pl.nes0x.islandkit.cards.configuration.ConfigurationJson
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.booleanValue
import pl.nes0x.islandkit.cards.configuration.entryLimits
import pl.nes0x.islandkit.cards.configuration.parseConfiguration
import pl.nes0x.islandkit.cards.configuration.stringValue
import pl.nes0x.islandkit.cards.configuration.targetKey

/** Native validation and the persisted Brief tap policy. */
object CardEntries {
    // Native cards are rendered in process, not in the provider's four-card IPC snapshot.
    internal const val MAX_NATIVE_BRIEF_CARDS = 32
    private val rules = EntryRules(
        BriefTapPolicy.KEEP_WITHOUT_PAGE,
        retainedLimits = mapOf(CardKinds.BRIEF to MAX_NATIVE_BRIEF_CARDS),
    )

    private inline fun <T> withCapacityFeedback(block: () -> T): T = try {
        block()
    } catch (problem: EntryCapacityExceeded) {
        throw ConfigurationProblem(R.string.studio_brief_capacity, problem.maximum)
    }
    val kinds: Set<String> get() = entryLimits.keys

    fun kindOf(raw: IslandConfiguration): String =
        raw.stringValue("kind").trim().lowercase().ifEmpty { CardKinds.ITEM }

    fun expiry(configuration: IslandConfiguration) = EntryLifetime.expiry(configuration)
    fun isLive(configuration: IslandConfiguration, now: Long) = EntryLifetime.isLive(configuration, now)

    class Publication(
        val live: Map<String, List<IslandConfiguration>>,
        val changes: Map<String, List<IslandConfiguration>>,
        val expired: List<Pair<String, IslandConfiguration>>,
        val nextExpiry: Long?,
    )

    fun publication(now: Long, load: (String) -> List<IslandConfiguration>): Publication =
        EntryLifetime.publication(now, load).run { Publication(live, changes, expired, nextExpiry) }

    fun upsert(
        entries: List<IslandConfiguration>,
        kind: String,
        key: String,
        input: IslandConfiguration,
        now: Long,
    ) = withCapacityFeedback { rules.upsert(entries, EntryUpdate(kind, key, input), now) }

    /** Apply a `batch` document in order. Nested commands are rejected. */
    fun batch(
        raw: IslandConfiguration,
        now: Long,
        load: (String) -> List<IslandConfiguration>,
    ): Map<String, List<IslandConfiguration>> {
        val array = ConfigurationJson.array(raw.stringValue("entries"))
        if (array.length() !in 1..ConfigurationJson.BATCH_LIMIT) {
            throw ConfigurationProblem(R.string.studio_batch_limit, ConfigurationJson.BATCH_LIMIT)
        }
        val updates = (0 until array.length()).asSequence().map { index ->
            val entry = parseConfiguration(array.getJSONObject(index))
            if (entry.stringValue(CardCommand.FIELD).isNotBlank() || entry.booleanValue("peek") || entry.booleanValue("expand")) {
                throw ConfigurationProblem(R.string.studio_batch_actions)
            }
            val kind = kindOf(entry)
            if (kind !in kinds) throw ConfigurationProblem(R.string.studio_unknown_type, kind)
            val key = targetKey(entry)
            if (kind == CardKinds.OPTION && '=' in key) {
                throw ConfigurationProblem(pl.nes0x.islandkit.cards.core.R.string.inline_switch_keys_cannot_contain_53832a4b)
            }
            EntryUpdate(kind, key, entry)
        }
        return withCapacityFeedback { rules.batch(updates, now, load) }
    }
}
