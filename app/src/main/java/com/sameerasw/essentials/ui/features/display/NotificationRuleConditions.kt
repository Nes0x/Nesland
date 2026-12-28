package com.sameerasw.essentials.ui.features.display

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.services.NotificationListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.nes0x.nesland.R

@Composable
internal fun notificationCategoryChoices(selected: String? = null): Map<String, String> {
    val choices = linkedMapOf(
        "" to stringResource(R.string.island_rule_category_any),
        "msg" to stringResource(R.string.island_rule_category_message),
        "email" to stringResource(R.string.island_rule_category_email),
        "call" to stringResource(R.string.island_rule_category_call),
        "missed_call" to stringResource(R.string.island_rule_category_missed_call),
        "alarm" to stringResource(R.string.island_rule_category_alarm),
        "event" to stringResource(R.string.island_rule_category_event),
        "reminder" to stringResource(R.string.island_rule_category_reminder),
        "progress" to stringResource(R.string.island_rule_category_progress),
        "navigation" to stringResource(R.string.island_rule_category_navigation),
        "social" to stringResource(R.string.island_rule_category_social),
        "promo" to stringResource(R.string.island_rule_category_promo),
        "service" to stringResource(R.string.island_rule_category_service),
        "status" to stringResource(R.string.island_rule_category_status),
        "sys" to stringResource(R.string.island_rule_category_system),
        "err" to stringResource(R.string.island_rule_category_error),
        "transport" to stringResource(R.string.island_rule_category_transport),
        "recommendation" to stringResource(R.string.island_rule_category_recommendation),
        "location" to stringResource(R.string.island_rule_category_location),
        "workout" to stringResource(R.string.island_rule_category_workout),
        "stopwatch" to stringResource(R.string.island_rule_category_stopwatch),
    )
    if (!selected.isNullOrEmpty() && selected !in choices) choices[selected] = stringResource(R.string.island_rule_category_unknown)
    return choices
}

@Composable
internal fun notificationChannelChoices(source: String?, saved: Set<String> = emptySet(), refresh: Int = 0): Map<String, String> {
    val snapshot by produceState<Pair<String?, Map<String, String?>>>(null to emptyMap(), source, refresh) {
        value = source to emptyMap()
        if (!source.isNullOrEmpty()) value = source to withContext(Dispatchers.IO) {
            NotificationListener.instance?.activeRuleChannels(source).orEmpty()
        }
    }
    val observed = snapshot.second.takeIf { snapshot.first == source }.orEmpty()
    val choices = linkedMapOf("" to stringResource(R.string.island_rule_channel_any))
    (observed.keys + saved).sorted().forEach { id ->
        choices[id] = observed[id]?.takeIf { it.isNotBlank() } ?: stringResource(R.string.island_rule_channel_unavailable, id)
    }
    return choices
}
