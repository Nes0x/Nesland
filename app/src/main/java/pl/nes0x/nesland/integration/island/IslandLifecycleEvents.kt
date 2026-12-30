package pl.nes0x.nesland.integration.island

import android.content.Context
import com.sameerasw.essentials.domain.registry.islandSourceLabels
import com.sameerasw.essentials.island.model.IslandStage
import com.sameerasw.essentials.island.model.IslandPresentationSources
import pl.nes0x.islandkit.cards.configuration.CardEventData
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.tasker.NeslandTaskerProtocol
import pl.nes0x.taskerislandintegration.tasker.TaskerEventOption
import pl.nes0x.taskerislandintegration.tasker.TaskerEventKeyOption
import pl.nes0x.taskerislandintegration.tasker.TaskerHostEventOptions
import pl.nes0x.taskerislandintegration.tasker.matchesEvent

internal enum class IslandLifecycleGroup { ISLAND, SOURCES, INTERACTION, VISIBILITY, ANY }

/** Additive native-only events. Never include a notification, app package or item identifier. */
internal enum class IslandLifecycleGesture(
    val wire: String,
    val title: Int,
    val description: Int,
    val group: IslandLifecycleGroup,
) {
    EXPANDED("island_expanded", R.string.island_lifecycle_expanded, R.string.island_lifecycle_stage_description, IslandLifecycleGroup.ISLAND),
    COLLAPSED("island_collapsed", R.string.island_lifecycle_collapsed, R.string.island_lifecycle_stage_description, IslandLifecycleGroup.ISLAND),
    ISLAND_SHOWN("island_shown", R.string.island_lifecycle_shown, R.string.island_lifecycle_visibility_description, IslandLifecycleGroup.ISLAND),
    ISLAND_HIDDEN("island_hidden", R.string.island_lifecycle_hidden, R.string.island_lifecycle_visibility_description, IslandLifecycleGroup.ISLAND),
    NOTIFICATION("notification_arrived", R.string.island_lifecycle_notification, R.string.island_lifecycle_notification_description, IslandLifecycleGroup.SOURCES),
    SOURCE_STARTED("source_started", R.string.island_lifecycle_source_started, R.string.island_lifecycle_source_description, IslandLifecycleGroup.SOURCES),
    SOURCE_STOPPED("source_stopped", R.string.island_lifecycle_source_stopped, R.string.island_lifecycle_source_description, IslandLifecycleGroup.SOURCES),
    BUILTIN_ANY("builtin_any", R.string.island_builtin_any, R.string.island_builtin_any_description, IslandLifecycleGroup.ANY),
    BUILTIN_TAP("builtin_tap", R.string.island_builtin_tap, R.string.island_builtin_interaction_description, IslandLifecycleGroup.INTERACTION),
    BUILTIN_LONG_PRESS("builtin_long_press", R.string.island_builtin_long_press, R.string.island_builtin_interaction_description, IslandLifecycleGroup.INTERACTION),
    BUILTIN_OPEN("builtin_open_requested", R.string.island_builtin_open, R.string.island_builtin_open_description, IslandLifecycleGroup.INTERACTION),
    BUILTIN_DISMISS("builtin_dismiss_requested", R.string.island_builtin_dismiss, R.string.island_builtin_dismiss_description, IslandLifecycleGroup.INTERACTION),
    BUILTIN_ADVANCE("builtin_advance", R.string.island_builtin_advance, R.string.island_builtin_advance_description, IslandLifecycleGroup.INTERACTION),
    BUILTIN_SHOWN("builtin_shown", R.string.island_builtin_shown, R.string.island_builtin_visibility_description, IslandLifecycleGroup.VISIBILITY),
    BUILTIN_HIDDEN("builtin_hidden", R.string.island_builtin_hidden, R.string.island_builtin_visibility_description, IslandLifecycleGroup.VISIBILITY),
    BUILTIN_EXPANDED("builtin_expanded", R.string.island_builtin_expanded, R.string.island_builtin_expanded_description, IslandLifecycleGroup.VISIBILITY),
    BUILTIN_COLLAPSED("builtin_collapsed", R.string.island_builtin_collapsed, R.string.island_builtin_expanded_description, IslandLifecycleGroup.VISIBILITY);

    val isActivitySource: Boolean get() = this == SOURCE_STARTED || this == SOURCE_STOPPED
    val isSource: Boolean get() = isActivitySource || group == IslandLifecycleGroup.INTERACTION || group == IslandLifecycleGroup.VISIBILITY
    val acceptsSourceFilter: Boolean get() = isSource || this == BUILTIN_ANY

    companion object {
        fun fromWire(value: String?) = entries.firstOrNull { it.wire == value }
    }
}

/** Fixed built-in source categories; no content identifiers. Keep historical activity wire keys. */
internal enum class IslandLifecycleSource(val pluginId: String, private val labelKey: String, val activityLike: Boolean = false) {
    CALL("call", "calls", true),
    TIMER("timer", "timer", true),
    PROGRESS("progress", "live_updates", true),
    MEDIA("media", "media", true),
    NAVIGATION("navigation", "navigation", true),
    TRAVEL("travel", "travel", true),
    CAFFEINATE("caffeinate", "caffeinate", true),
    FLASHLIGHT("flashlight", "flashlight", true),
    NFC("nfc", "nfc"),
    OTHER_PROFILE("other_profile", "other_profile"),
    GOOGLE_SPORTS("google_sports", "google_sports"),
    HOTSPOT("hotspot", "hotspot", true),
    TIME("time", "time"),
    BATTERY("battery", "battery"),
    BRIEF("brief", "brief"),
    NOTIFICATIONS("notifications", "notifications"),
    DEVICE_STATE("device_state", "device_state"),
    CONSCIOUS_GATE("conscious_gate", "conscious_gate"),
    CALENDAR("calendar", "calendar"),
    SOUND_MODE("sound_mode", "sound_mode"),
    NETWORK("network", "network"),
    DEVICES("devices", "devices"),
    STARLINK("starlink", "starlink"),
    ALARM("alarm", "alarm");

    val label: Int get() = islandSourceLabels.getValue(labelKey).title

    companion object {
        private val byPlugin = entries.associateBy { it.pluginId }
        private val byGroup = entries.associateBy { it.labelKey }

        /** Accept historical wire keys and the grouped native source identity. */
        fun fromPlugin(pluginId: String): IslandLifecycleSource? =
            byPlugin[pluginId] ?: byGroup[pluginId] ?: fromItem(pluginId, null)

        fun fromItem(pluginId: String, priorityGroup: String?): IslandLifecycleSource? =
            IslandPresentationSources.sourceGroup(pluginId, priorityGroup)?.let(byGroup::get)
    }
}

/** Event production and matching share one native schema, leaving historical filters intact. */
internal object IslandLifecycleEvents {
    const val KIND = "island_lifecycle"

    val choices = IslandLifecycleGesture.entries.map { gesture ->
        TaskerEventOption(
            gesture = gesture.wire,
            label = gesture.title,
            explanation = gesture.description,
            keyOptions = if (gesture.acceptsSourceFilter) IslandLifecycleSource.entries
                .filter { !gesture.isActivitySource || it.activityLike }
                .map { TaskerEventKeyOption(it.pluginId, it.label) }
            else emptyList(),
            keyPrompt = R.string.island_lifecycle_source_filter,
            clearFiltersLabel = R.string.island_lifecycle_clear_filters,
        )
    }

    val editorOptions = TaskerHostEventOptions(
        choices = choices,
        wildcardLabel = R.string.island_lifecycle_custom_any,
        wildcardExplanation = R.string.island_lifecycle_custom_any_description,
        groupLabel = R.string.island_lifecycle_group,
    )

    fun event(gesture: IslandLifecycleGesture, source: IslandLifecycleSource? = null): CardEventData {
        require(gesture != IslandLifecycleGesture.BUILTIN_ANY)
        require(gesture.isSource == (source != null))
        require(!gesture.isActivitySource || source?.activityLike == true)
        return CardEventData(
            kind = KIND,
            key = source?.pluginId.orEmpty(),
            gesture = gesture.wire,
            identifier = "",
            value = "",
            data = "",
        )
    }

    fun isLifecycleFilter(configuration: IslandConfiguration, gestureField: String): Boolean =
        IslandLifecycleGesture.fromWire(configuration[gestureField]) != null

    /** Old wildcard profiles continue to match custom element gestures only. */
    fun matches(configuration: IslandConfiguration, event: IslandConfiguration, gestureField: String): Boolean {
        val filter = IslandLifecycleGesture.fromWire(configuration[gestureField])
        if ((filter != null) != (event["kind"] == KIND)) return false
        if (filter != IslandLifecycleGesture.BUILTIN_ANY) return configuration.matchesEvent(event, gestureField)
        val gesture = IslandLifecycleGesture.fromWire(event["gesture"]) ?: return false
        if (gesture == IslandLifecycleGesture.BUILTIN_ANY) return false
        val source = if (gesture == IslandLifecycleGesture.NOTIFICATION) IslandLifecycleSource.NOTIFICATIONS.pluginId else event["key"].orEmpty()
        if (configuration["key"].orEmpty().let { it.isNotBlank() && it != source }) return false
        return (configuration - gestureField - "key").matchesEvent(event, gestureField)
    }

    fun emit(context: Context, event: CardEventData) = NeslandTaskerProtocol.emit(context, event)
}

/**
 * Main-thread tracker owned by the real coordinator. Observe baselines on startup and while
 * delivery is suppressed, so preview/configuration changes cannot manufacture an event.
 */
internal class IslandLifecycleTracker {
    private var expanded: Boolean? = null
    private val sourcePresence = HashMap<IslandLifecycleSource, Boolean>()
    private var previousPresentation: BuiltInPresentation? = null

    private data class BuiltInPresentation(
        val islandVisible: Boolean,
        val visible: Set<IslandLifecycleSource>,
        val expanded: IslandLifecycleSource?,
    )

    fun stage(stage: IslandStage, deliver: Boolean): CardEventData? {
        val next = stage == IslandStage.Expanded
        val previous = expanded
        // Do not report the collapse of an expanded preview after it is closed.
        expanded = if (deliver) next else null
        if (!deliver || previous == null || previous == next) return null
        return IslandLifecycleEvents.event(
            if (next) IslandLifecycleGesture.EXPANDED else IslandLifecycleGesture.COLLAPSED,
        )
    }

    fun activity(pluginId: String, present: Boolean, deliver: () -> Boolean): CardEventData? {
        val source = IslandLifecycleSource.fromPlugin(pluginId)?.takeIf { it.activityLike } ?: return null
        val previous = sourcePresence.put(source, present)
        if (previous == null || previous == present || !deliver()) return null
        return IslandLifecycleEvents.event(
            if (present) IslandLifecycleGesture.SOURCE_STARTED else IslandLifecycleGesture.SOURCE_STOPPED,
            source,
        )
    }

    /** Source-level presence, not individual alert identities. Never replay a hidden/locked/preview baseline. */
    fun presentation(
        islandVisible: Boolean,
        visible: Set<IslandLifecycleSource>,
        focusedExpanded: IslandLifecycleSource?,
        deliver: Boolean,
    ): List<CardEventData> {
        val next = BuiltInPresentation(islandVisible, visible.toSet(), focusedExpanded)
        val previous = previousPresentation
        previousPresentation = next.takeIf { deliver }
        if (!deliver || previous == null || previous == next) return emptyList()
        return buildList {
            if (previous.islandVisible != next.islandVisible) add(IslandLifecycleEvents.event(
                if (next.islandVisible) IslandLifecycleGesture.ISLAND_SHOWN else IslandLifecycleGesture.ISLAND_HIDDEN,
            ))
            if (previous.expanded != next.expanded) {
                previous.expanded?.let { add(IslandLifecycleEvents.event(IslandLifecycleGesture.BUILTIN_COLLAPSED, it)) }
            }
            (previous.visible - next.visible).forEach { add(IslandLifecycleEvents.event(IslandLifecycleGesture.BUILTIN_HIDDEN, it)) }
            (next.visible - previous.visible).forEach { add(IslandLifecycleEvents.event(IslandLifecycleGesture.BUILTIN_SHOWN, it)) }
            if (previous.expanded != next.expanded) {
                next.expanded?.let { add(IslandLifecycleEvents.event(IslandLifecycleGesture.BUILTIN_EXPANDED, it)) }
            }
        }
    }

    fun reset() {
        expanded = null
        sourcePresence.clear()
        previousPresentation = null
    }
}
