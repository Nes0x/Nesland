package com.sameerasw.essentials.ui.features.display

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import com.sameerasw.essentials.translation.TranslatableText

import pl.nes0x.nesland.ui.design.NeslandChoiceSheet
import pl.nes0x.nesland.ui.design.NavigationSwipeActions
import pl.nes0x.nesland.ui.design.NavigationSwipePreference
import pl.nes0x.nesland.ui.design.rememberNavigationSwipeEnabled
import pl.nes0x.nesland.ui.design.NeslandSelectionConfirmFooter
import pl.nes0x.nesland.ui.design.SelectionOption
import pl.nes0x.nesland.ui.design.SelectionStyle
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.sameerasw.essentials.utils.HapticUtil
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.ui.navigation.LocalHostedDetailRoute
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import pl.nes0x.nesland.R
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.ui.core.sheets.RuleAppSingleSelectionSheet
import com.sameerasw.essentials.ui.core.sheets.RuleAppMultiSelectionSheet
import com.sameerasw.essentials.island.model.*
import com.sameerasw.essentials.island.remote.ProviderDiscovery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IslandRuleScreen(
    savedRule: String?,
    onClose: () -> Unit,
    isActive: Boolean = true,
    settings: SettingsRepository = rememberRuleSettings(),
) {
    val (store, apps, labels) = rememberRuleData(settings)
    val rules = store.rules
    val view = LocalView.current
    fun haptic() = HapticUtil.performVirtualKeyHaptic(view)
    val appContext = LocalContext.current.applicationContext
    val editing = remember(savedRule) { DisplayRule.read(savedRule).singleOrNull() }
    val allApps = stringResource(R.string.island_rule_all)
    val choices = remember(apps, allApps) { mapOf("" to allApps) + apps }
    fun save(rule: DisplayRule?) {
        haptic()
        store.replace(editing, rule)
        onClose()
    }

    var target by rememberSaveable(savedRule, stateSaver = RuleTargetSaver) { mutableStateOf(editing?.target ?: RuleTarget(ScreenMode.ALWAYS)) }
    var ruleName by rememberSaveable(savedRule) { mutableStateOf(editing?.name.orEmpty()) }
    val providerOnly = target.groups == setOf(PROVIDER_RULE_GROUP)
    val briefOnly = providerOnly && target.providerSurface == ProviderSurface.BRIEF
    val knownProviders by produceState<Map<String, String>>(emptyMap(), appContext, providerOnly) {
        if (providerOnly) {
            value = withContext(Dispatchers.IO) {
                ProviderDiscovery.query(appContext).associate { it.packageName to it.label }
            }
        }
    }
    val sourceApps = remember(apps, knownProviders) { apps + knownProviders }
    val providerAppChoices = remember(allApps, knownProviders, target.sources, apps) {
        mapOf("" to allApps) + knownProviders + target.sources.associateWith { sourceApps[it] ?: it }
    }
    var style by rememberSaveable(savedRule) { mutableStateOf(editing?.presentation?.takeUnless { it in labels.locations } ?: Presentation.COMPACT) }
    var inheritPresentation by rememberSaveable(savedRule) { mutableStateOf(editing?.inheritPresentation ?: true) }
    var location by rememberSaveable(savedRule) {
        mutableStateOf(editing?.presentation?.takeIf { it in labels.locations } ?: Presentation.COMPACT)
    }
    var textQuery by rememberSaveable(savedRule) { mutableStateOf(editing?.target?.notificationText?.query.orEmpty()) }
    var textField by rememberSaveable(savedRule) {
        mutableStateOf(editing?.target?.notificationText?.field ?: NotificationTextField.TITLE_OR_BODY)
    }
    var textMatch by rememberSaveable(savedRule) {
        mutableStateOf(editing?.target?.notificationText?.match ?: NotificationTextMatch.CONTAINS)
    }
    val textCondition = textQuery.trim().takeIf { target.includesNotifications && it.isNotEmpty() }
        ?.let { NotificationTextCondition(textField, textMatch, it) }
    val savedTarget = target.copy(
        notificationText = textCondition,
        notificationChannelId = target.notificationChannelId.takeIf { target.includesNotifications && target.sources.size == 1 },
        notificationCategory = target.notificationCategory.takeIf { target.includesNotifications },
        providerItemId = target.providerItemId?.trim()?.takeIf { it.isNotEmpty() },
    )
    val effectiveStyle = if (briefOnly && style != Presentation.HIDDEN) Presentation.NORMAL else style
    val visibleStyles = remember(labels, briefOnly) {
        if (briefOnly) labels.styles.filterKeys { it == Presentation.NORMAL || it == Presentation.HIDDEN }
        else labels.styles
    }
    val showLocation = !inheritPresentation && effectiveStyle == Presentation.COMPACT && target.includesNotifications
    var options by rememberSaveable(savedRule, stateSaver = RuleOptionsSaver) { mutableStateOf(editing?.options ?: NotificationOptions.Default) }
    var grouping by rememberSaveable(savedRule) { mutableStateOf(editing?.grouping ?: NotificationGrouping.DEFAULT) }
    var exceptions by rememberSaveable(savedRule, stateSaver = RuleExceptionsSaver) { mutableStateOf(editing?.exceptions.orEmpty() - VisibilityException.OWNER) }
    var ownerVisibility by rememberSaveable(savedRule) { mutableStateOf(editing?.ownerVisibility ?: OwnerVisibility.INHERIT) }
    var ownerPresentation by rememberSaveable(savedRule) { mutableStateOf(editing?.ownerPresentation) }
    var ownerGrouping by rememberSaveable(savedRule) { mutableStateOf(editing?.ownerGrouping ?: NotificationGrouping.DEFAULT) }
    var ownerOptions by rememberSaveable(savedRule, stateSaver = RuleOptionsSaver) { mutableStateOf(editing?.ownerOptions ?: NotificationOptions.Default) }
    val presentation = if (inheritPresentation) Presentation.NORMAL else if (showLocation) location else effectiveStyle
    val baseVisible = presentation != Presentation.HIDDEN
    val effectiveOwnerPresentation = ownerPresentation?.let { style ->
        when {
            briefOnly && style != Presentation.HIDDEN -> Presentation.NORMAL
            !target.includesNotifications && style == Presentation.COMPACT_INLINE -> Presentation.COMPACT
            else -> style
        }
    }
    val insideVisible = effectiveOwnerPresentation?.let { it != Presentation.HIDDEN } ?: (baseVisible && ownerVisibility != OwnerVisibility.HIDE)
    val visible = baseVisible || (insideVisible && target.ownerAppCondition != OwnerAppCondition.OUTSIDE)
    val configureNotifications = baseVisible && target.includesNotifications
    val configureOwnerNotifications = insideVisible && target.includesNotifications && target.ownerAppCondition != OwnerAppCondition.OUTSIDE
    val draft = DisplayRule(
        target = savedTarget,
        presentation = presentation,
        exceptions = if (ownerVisibility == OwnerVisibility.SHOW && ownerPresentation == null) exceptions + VisibilityException.OWNER else exceptions,
        inheritPresentation = inheritPresentation,
        hideInOwnerApp = ownerVisibility == OwnerVisibility.HIDE && ownerPresentation == null,
        ownerPresentation = effectiveOwnerPresentation,
        ownerGrouping = if (target.includesNotifications) ownerGrouping else NotificationGrouping.DEFAULT,
        ownerOptions = if (target.includesNotifications) ownerOptions else NotificationOptions.Default,
        enabled = editing?.enabled ?: true,
        options = if (target.includesNotifications) options else NotificationOptions.Default,
        grouping = if (target.includesNotifications) grouping else NotificationGrouping.DEFAULT,
        name = ruleName.trim().takeIf { it.isNotEmpty() },
    )
    var section by rememberSaveable(savedRule) { mutableStateOf(RuleEditorSection.CONTENT) }
    var howDetails by rememberSaveable(savedRule) { mutableStateOf<RuleHowDetails?>(null) }
    var contentFiltersExpanded by rememberSaveable(savedRule) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(savedRule) { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable(savedRule) { mutableStateOf(false) }
    val baseline = remember(savedRule) {
        editing ?: DisplayRule(
            target = RuleTarget(ScreenMode.ALWAYS),
            presentation = Presentation.NORMAL,
            enabled = true,
            inheritPresentation = true,
        )
    }
    fun requestClose() {
        if (draft != baseline) confirmDiscard = true else onClose()
    }
    fun goTo(page: RuleEditorSection) {
        if (section == page) return
        haptic()
        section = page
        howDetails = null
    }
    fun requestBack() {
        val previous = section.previous
        if (previous != null) goTo(previous) else requestClose()
    }
    fun toggleHow(page: RuleHowDetails) {
        haptic()
        howDetails = when {
            page == RuleHowDetails.OWNER && howDetails == RuleHowDetails.OWNER_NOTIFICATIONS -> null
            page == RuleHowDetails.OWNER_NOTIFICATIONS && howDetails == page -> RuleHowDetails.OWNER
            else -> page.takeUnless { howDetails == it }
        }
    }

    var refreshChannels by rememberSaveable { mutableIntStateOf(0) }
    val channelChoices = notificationChannelChoices(
        target.sources.singleOrNull().takeIf { target.includesNotifications },
        setOfNotNull(target.notificationChannelId), refreshChannels,
    )
    val categoryChoices = notificationCategoryChoices(target.notificationCategory)
    val summaries = ruleSummaries(draft, labels, sourceApps, channelChoices, categoryChoices)
    val lastStep = section == RuleEditorSection.HOW
    val swipeEnabled = rememberNavigationSwipeEnabled(NavigationSwipePreference.APP, settings)
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val swipe = NavigationSwipeActions(
        previous = section.previous?.let { previous -> { goTo(previous) } },
        next = section.next?.let { next -> { goTo(next) } },
    ).takeIf { swipeEnabled && isActive && !imeVisible && !confirmDelete && !confirmDiscard }

    PredictiveBackAction(enabled = isActive && !confirmDelete && !confirmDiscard && (section != RuleEditorSection.CONTENT || draft != baseline || LocalHostedDetailRoute.current == null)) { requestBack() }
    RulePage(if (editing == null) R.string.island_rule_add else R.string.island_rule_edit, ::requestBack, reserveDockSpace = true, swipe = swipe) {
        RuleStepSelector(section, ::goTo)
        val stepScroll = key(section) { rememberScrollState() }
        Column(
            Modifier.weight(1f).fillMaxWidth().testTag("rule_editor_step_body").verticalScroll(stepScroll),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RuleStepHeading(section)
            when (section) {
                RuleEditorSection.CONTENT -> {
                    RuleMultiChoice(
                        stringResource(R.string.island_rule_group), labels.groups, "", target.groups,
                        icon = R.drawable.rounded_notifications_24,
                        optionsProvider = { rememberRuleSourceOptions(it, settings) },
                    ) {
                        val keepProviderFilters = it == setOf(PROVIDER_RULE_GROUP)
                        target = target.copy(
                            group = it.encodeRuleValues(),
                            providerSurface = target.providerSurface.takeIf { keepProviderFilters },
                            providerItemId = target.providerItemId.takeIf { keepProviderFilters },
                            notificationChannelId = if (it.isEmpty() || NOTIFICATION_RULE_GROUP in it) target.notificationChannelId else null,
                            notificationCategory = if (it.isEmpty() || NOTIFICATION_RULE_GROUP in it) target.notificationCategory else null,
                        )
                    }
                    RuleAppMultiChoice(labels.sourceLabel, if (providerOnly) providerAppChoices else choices, target.sources, R.drawable.rounded_apps_24, restrictToChoices = providerOnly) { sources ->
                        target = target.copy(
                            source = sources.encodeRuleValues(),
                            providerItemId = target.providerItemId.takeIf { sources == target.sources },
                            notificationChannelId = target.notificationChannelId.takeIf { sources == target.sources },
                        )
                    }
                    if (providerOnly || target.includesNotifications) {
                        RuleDisclosure(
                            title = stringResource(R.string.island_rule_advanced_filters),
                            summary = summaries.filters,
                            expanded = contentFiltersExpanded,
                            onToggle = { haptic(); contentFiltersExpanded = !contentFiltersExpanded },
                            icon = R.drawable.rounded_filter_alt_24,
                            modifier = Modifier.testTag("rule_editor_filters"),
                        ) {
                            if (providerOnly) RuleProviderFilters(target, labels.providerSurfaces) { target = it }
                            if (target.includesNotifications) {
                                Column(Modifier.whatsNewSetting("island_rule_notification_category", ISLAND_BEHAVIOR_FEATURE_ID)) {
                                    RuleChoice(stringResource(R.string.island_rule_notification_category), categoryChoices, target.notificationCategory.orEmpty()) {
                                        target = target.copy(notificationCategory = it.ifEmpty { null })
                                    }
                                }
                                if (target.sources.size == 1) {
                                    Column(Modifier.whatsNewSetting("island_rule_notification_channel", ISLAND_BEHAVIOR_FEATURE_ID)) {
                                        RuleChoice(stringResource(R.string.island_rule_notification_channel), channelChoices, target.notificationChannelId.orEmpty()) {
                                            target = target.copy(notificationChannelId = it.ifEmpty { null })
                                        }
                                        if (channelChoices.size == 1) TranslatableText(stringResId = R.string.island_rule_channel_wait, style = MaterialTheme.typography.bodySmall)
                                        TextButton(modifier = Modifier.translationEditTarget(R.string.island_rule_channel_refresh), onClick = { refreshChannels++ }) { Text(stringResource(R.string.island_rule_channel_refresh)) }
                                    }
                                }
                                OutlinedTextField(
                                    value = textQuery,
                                    onValueChange = {
                                        if (it.length <= NOTIFICATION_RULE_TEXT_LIMIT) textQuery = it
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { TranslatableText(stringResId = R.string.island_rule_text_query) },
                                    leadingIcon = { RuleAccentIcon(R.drawable.rounded_search_24) },
                                    singleLine = true,
                                    supportingText = { TranslatableText(stringResId = R.string.island_rule_text_help) },
                                )
                                if (textQuery.isNotBlank()) {
                                    RuleChoice(stringResource(R.string.island_rule_text_field), labels.textFields, textField) { textField = it }
                                    RuleChoice(stringResource(R.string.island_rule_text_match), labels.textMatches, textMatch) { textMatch = it }
                                }
                            }
                        }
                    }
                }
                RuleEditorSection.WHEN -> {
                    RuleMultiChoice(stringResource(R.string.island_rule_mode), labels.modes, ScreenMode.ALWAYS, target.screenModes - ScreenMode.ALWAYS, icon = R.drawable.rounded_fullscreen_portrait_24) {
                        target = target.withScreenModes(it)
                    }
                    Column(Modifier.whatsNewSetting("island_rule_owner_context", ISLAND_BEHAVIOR_FEATURE_ID)) {
                        RuleChoice(
                            stringResource(R.string.island_rule_when_owner), labels.ownerConditions, target.ownerAppCondition,
                            icon = R.drawable.rounded_smartphone_24,
                        ) { target = target.copy(ownerAppCondition = it) }
                        RuleInlineHelp(R.string.island_rule_when_owner_help)
                    }
                    RuleAppMultiChoice(labels.foregroundLabel, choices, target.foregroundApps, R.drawable.rounded_smartphone_24) {
                        target = target.copy(foreground = it.encodeRuleValues())
                    }
                }
                RuleEditorSection.HOW -> {
                    val presentationChoices = mapOf(RuleViewChoice(null) to labels.inherit) + visibleStyles.mapKeys { RuleViewChoice(it.key) }
                    RuleChoice(
                        stringResource(if (target.ownerAppCondition == OwnerAppCondition.ANY) R.string.island_rule_outer_presentation else R.string.island_rule_editor_presentation), presentationChoices,
                        RuleViewChoice(effectiveStyle.takeUnless { inheritPresentation }), icon = ruleStyleIcon(presentation),
                    ) { choice ->
                        inheritPresentation = choice.style == null
                        choice.style?.let { style = it }
                    }
                    val description = stringResource(when {
                        inheritPresentation -> R.string.island_rule_inherit_view_desc
                        providerOnly && (effectiveStyle == Presentation.EXPANDED || effectiveStyle == Presentation.LINE) -> R.string.island_rule_provider_view_help
                        providerOnly && effectiveStyle == Presentation.COMPACT -> R.string.island_rule_provider_compact_help
                        effectiveStyle == Presentation.NORMAL -> R.string.island_rule_normal_desc
                        effectiveStyle == Presentation.EXPANDED -> R.string.island_rule_expanded_desc
                        effectiveStyle == Presentation.LINE -> R.string.island_rule_line_desc
                        effectiveStyle == Presentation.HIDDEN -> R.string.island_rule_hidden_desc
                        else -> R.string.island_rule_compact_desc
                    })
                    if (!inheritPresentation) Text(description, style = MaterialTheme.typography.bodySmall)
                    if (showLocation) {
                        RuleChoice(stringResource(R.string.island_rule_icon_location), labels.locations, location, icon = R.drawable.rounded_apps_24) { location = it }
                    }
                    if (configureNotifications) {
                        RuleDisclosure(
                            title = stringResource(R.string.island_section_notifications),
                            summary = labels.notificationSummary(grouping, options),
                            modifier = Modifier.whatsNewSetting("island_display_rules", ISLAND_BEHAVIOR_FEATURE_ID),
                            expanded = howDetails == RuleHowDetails.NOTIFICATIONS,
                            onToggle = { toggleHow(RuleHowDetails.NOTIFICATIONS) },
                            icon = R.drawable.rounded_notifications_24,
                        ) {
                            RuleNotificationSettings(labels, draft, onGrouping = { grouping = it }, onOptions = { options = it })
                            if (grouping == NotificationGrouping.SEPARATE) {
                                TranslatableText(stringResId = if (settings.isIslandNotifConversationsEnabled()) R.string.island_rule_conversation_on
                                        else R.string.island_rule_conversation_off, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (target.ownerAppCondition != OwnerAppCondition.OUTSIDE) {
                        RuleDisclosure(
                            title = stringResource(R.string.island_rule_owner_section),
                            summary = labels.effectSummary(draft.effect(inside = true, overridesOnly = true), target.includesNotifications),
                            expanded = howDetails == RuleHowDetails.OWNER || howDetails == RuleHowDetails.OWNER_NOTIFICATIONS,
                            onToggle = { toggleHow(RuleHowDetails.OWNER) },
                            modifier = Modifier.testTag("rule_editor_owner_details"),
                            icon = R.drawable.rounded_smartphone_24,
                        ) {
                            Column(Modifier.whatsNewSetting("island_rule_owner_presentation", ISLAND_BEHAVIOR_FEATURE_ID)) {
                                val ownerViewChoices = labels.ownerChoices.mapKeys { RuleOwnerViewChoice(null, it.key) } +
                                    visibleStyles.filterKeys { it != Presentation.HIDDEN }.map { (style, _) ->
                                        RuleOwnerViewChoice(style) to labels.styleLabel(style, target.includesNotifications)
                                    }.toMap() +
                                    (if (target.includesNotifications && !briefOnly) mapOf(RuleOwnerViewChoice(Presentation.COMPACT_INLINE) to labels.styleLabel(Presentation.COMPACT_INLINE, true)) else emptyMap()) +
                                    (if (ownerPresentation == Presentation.HIDDEN) mapOf(RuleOwnerViewChoice(Presentation.HIDDEN) to labels.styles.getValue(Presentation.HIDDEN)) else emptyMap())
                                RuleChoice(
                                    stringResource(R.string.island_rule_exception_owner), ownerViewChoices,
                                    RuleOwnerViewChoice(effectiveOwnerPresentation, if (effectiveOwnerPresentation == null) ownerVisibility else OwnerVisibility.INHERIT),
                                    icon = R.drawable.rounded_smartphone_24,
                                ) { choice ->
                                    ownerPresentation = choice.style
                                    ownerVisibility = choice.visibility
                                }
                                RuleInlineHelp(R.string.island_rule_owner_presentation_help)
                            }
                            if (configureOwnerNotifications) {
                                RuleDisclosure(
                                    title = stringResource(R.string.island_rule_owner_notification_options),
                                    summary = labels.notificationSummary(ownerGrouping, ownerOptions),
                                    expanded = howDetails == RuleHowDetails.OWNER_NOTIFICATIONS,
                                    onToggle = { toggleHow(RuleHowDetails.OWNER_NOTIFICATIONS) },
                                    icon = R.drawable.rounded_notifications_24,
                                ) {
                                    RuleNotificationSettings(labels, draft.copy(grouping = ownerGrouping, options = ownerOptions),
                                        onGrouping = { ownerGrouping = it }, onOptions = { ownerOptions = it }, insideOwner = true)
                                }
                            }
                        }
                    }
                    if (visible) {
                        RuleDisclosure(
                            title = stringResource(R.string.island_rule_exception_short),
                            summary = exceptions.takeIf { it.isNotEmpty() }?.let(labels::exceptions),
                            expanded = howDetails == RuleHowDetails.EXCEPTIONS,
                            onToggle = { toggleHow(RuleHowDetails.EXCEPTIONS) },
                            icon = R.drawable.rounded_visibility_off_24,
                        ) {
                            RuleExceptions(labels, exceptions) {
                                haptic()
                                exceptions = it
                            }
                        }
                    }
                    RuleHelpDisclosure(
                        stringResource(R.string.island_rule_view_help_title),
                        if (providerOnly) R.string.island_rule_provider_action_help else R.string.island_rule_hint,
                    )
                    OutlinedTextField(
                        value = ruleName,
                        onValueChange = { if (it.length <= RULE_NAME_LIMIT && it.none { char -> Character.isISOControl(char) }) ruleName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { TranslatableText(stringResId = R.string.island_rule_name) },
                        leadingIcon = { RuleAccentIcon(R.drawable.rounded_edit_note_24) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                    RuleDisclosure(
                        title = stringResource(R.string.island_rule_priority_title),
                        expanded = howDetails == RuleHowDetails.PRIORITY,
                        onToggle = { toggleHow(RuleHowDetails.PRIORITY) },
                        modifier = Modifier.testTag("rule_editor_priority"),
                        icon = R.drawable.rounded_checklist_24,
                    ) {
                        TranslatableText(stringResId = R.string.island_rule_priority_help, style = MaterialTheme.typography.bodySmall)
                        if (configureNotifications) {
                            val inherited = labels.inherited(draft)
                            if (inherited.isNotEmpty()) {
                                TranslatableText(stringResId = R.string.island_rule_review_inherited, formatArgs = listOf(inherited.joinToString(", ")), style = MaterialTheme.typography.bodySmall)
                                InheritanceHelp()
                            }
                        }
                    }
                    if (editing != null) {
                        TextButton(modifier = Modifier.translationEditTarget(R.string.island_rule_remove), onClick = { confirmDelete = true }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                            RuleIcon(R.drawable.rounded_delete_24)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.island_rule_remove))
                        }
                    }
                }
            }
        }
        if (lastStep && rules.any { it != editing && it.target == savedTarget }) {
            TranslatableText(stringResId = R.string.island_rule_replace, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = ::requestClose) { Text(stringResource(android.R.string.cancel)) }
            Button(
                onClick = { section.next?.let(::goTo) ?: save(draft) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                TranslatableText(stringResId = if (lastStep) R.string.island_rule_save else R.string.island_rule_step_next)
                if (!lastStep) {
                    Spacer(Modifier.width(8.dp))
                    RuleIcon(R.drawable.rounded_arrow_forward_24)
                }
            }
        }
    }
    if (confirmDelete && editing != null) {
        NeslandDialog(
            severity = MessageSeverity.Warning,
            onDismissRequest = { confirmDelete = false },
            title = { TranslatableText(stringResId = R.string.island_rule_delete_confirm) },
            confirmButton = {
                NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(R.string.island_rule_remove), destructive = true, onClick = { confirmDelete = false; save(null) }) { Text(stringResource(R.string.island_rule_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
    if (confirmDiscard) {
        NeslandDialog(
            severity = MessageSeverity.Warning,
            onDismissRequest = { confirmDiscard = false },
            title = { TranslatableText(stringResId = R.string.island_discard_title) },
            text = { TranslatableText(stringResId = R.string.island_discard_desc) },
            confirmButton = {
                NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(R.string.island_discard_action), destructive = true, onClick = { confirmDiscard = false; onClose() }) { Text(stringResource(R.string.island_discard_action)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.translationEditTarget(R.string.island_discard_stay), onClick = { confirmDiscard = false }) { Text(stringResource(R.string.island_discard_stay)) }
            },
        )
    }
}

@Composable
private fun RuleNotificationSettings(
    labels: IslandRuleLabels,
    rule: DisplayRule,
    onGrouping: (NotificationGrouping) -> Unit,
    onOptions: (NotificationOptions) -> Unit,
    insideOwner: Boolean = false,
) {
    val options = rule.options
    val grouping = rule.grouping
    RuleInlineHelp(if (insideOwner) R.string.island_rule_owner_options_help else R.string.island_rule_options_inheritance)
    RuleChoice(labels.groupingLabel, labels.groupingChoices, grouping, icon = R.drawable.rounded_notifications_24) { onGrouping(it) }
    RuleChoice(labels.iconTitle, labels.icons, options.icon, icon = R.drawable.rounded_grid_view_24) {
        onOptions(options.copy(
            icon = it,
            appIconMinCount = if (it == GroupIcon.APP) options.appIconMinCount else DEFAULT_APP_ICON_MIN_COUNT,
        ))
    }
    if (options.icon == GroupIcon.APP) {
        RuleAppIconThreshold(options.appIconMinCount) { onOptions(options.copy(appIconMinCount = it)) }
    }
    RuleChoice(labels.pulseTitle, labels.pulses, options.pulse, icon = R.drawable.rounded_flash_on_24) {
        onOptions(options.copy(pulse = it))
    }
    RuleChoice(labels.panelTitle, labels.layouts, options.panel, icon = R.drawable.rounded_view_headline_24) {
        onOptions(options.copy(panel = it))
    }
    RuleChoice(labels.carouselTitle, labels.layouts, options.carousel, icon = R.drawable.rounded_swipe_right_alt_24) {
        onOptions(options.copy(carousel = it))
    }
    RuleHelpDisclosure(
        stringResource(R.string.island_rule_notification_help_title),
        R.string.island_rule_grouping_help,
        R.string.island_rule_conversation_help,
        R.string.island_rule_layout_help,
    )
}

@Composable
private fun RuleExceptions(
    labels: IslandRuleLabels,
    exceptions: Set<VisibilityException>,
    onChange: (Set<VisibilityException>) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            TranslatableText(stringResId = R.string.island_rule_override, style = MaterialTheme.typography.bodySmall)
            val screenExceptions = allVisibilityExceptions - VisibilityException.OWNER
            screenExceptions.forEach { exception ->
                val checked = exception in exceptions
                Row(
                    Modifier.fillMaxWidth().toggleable(
                        value = checked,
                        role = Role.Checkbox,
                        onValueChange = { selected ->
                            onChange(if (selected) exceptions + exception else exceptions - exception)
                        },
                    ).padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RuleAccentIcon(labels.exceptionIcons.getValue(exception))
                    Text(labels.exceptionLabels.getValue(exception), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Checkbox(checked = checked, onCheckedChange = null)
                }
            }
            TextButton(
                onClick = {
                    onChange(if (exceptions == screenExceptions) emptySet() else screenExceptions)
                },
                modifier = Modifier.translationEditTarget(if (exceptions == screenExceptions) R.string.island_rule_exception_clear else R.string.island_rule_exception_all).fillMaxWidth(),
            ) {
                Text(stringResource(if (exceptions == screenExceptions) R.string.island_rule_exception_clear else R.string.island_rule_exception_all))
            }
        }
    }
}

@Composable
private fun InheritanceHelp() {
    TranslatableText(stringResId = R.string.island_rule_options_inheritance, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun RuleProviderFilters(
    target: RuleTarget,
    surfaces: Map<ProviderSurface, String>,
    onChange: (RuleTarget) -> Unit,
) {
    val any = stringResource(R.string.island_rule_provider_any_surface)
    val choices = mapOf("" to any) + surfaces.mapKeys { it.key.name }
    RuleChoice(
        stringResource(R.string.island_rule_provider_surface),
        choices,
        target.providerSurface?.name.orEmpty(),
        icon = R.drawable.rounded_grid_view_24,
        optionsProvider = { values ->
            values.map { (wire, label) ->
                val surface = ProviderSurface.entries.firstOrNull { it.name == wire }
                SelectionOption(wire, label, iconRes = surface?.let { ruleChoiceIcon(it, R.drawable.rounded_grid_view_24) }
                    ?: R.drawable.rounded_checklist_24)
            }
        },
    ) { selection -> onChange(target.copy(providerSurface = ProviderSurface.entries.firstOrNull { it.name == selection })) }
    TranslatableText(stringResId = R.string.island_rule_provider_surface_help, style = MaterialTheme.typography.bodySmall)
    if (target.sources.size == 1) {
        OutlinedTextField(
            value = target.providerItemId.orEmpty(),
            onValueChange = {
                if (it.length <= PROVIDER_RULE_ITEM_ID_LIMIT && it.none { char -> Character.isISOControl(char) }) {
                    onChange(target.copy(providerItemId = it.takeIf { id -> id.isNotEmpty() }))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { TranslatableText(stringResId = R.string.island_rule_provider_id) },
            singleLine = true,
            supportingText = { TranslatableText(stringResId = R.string.island_rule_provider_id_help) },
        )
    } else {
        TranslatableText(stringResId = R.string.island_rule_provider_one_app_help, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun RuleSourceIcon(packageName: String?, fallbackIcon: Int) {
    val pm = LocalContext.current.packageManager
    val bitmap by produceState<ImageBitmap?>(null, pm, packageName) {
        value = null
        if (packageName != null) {
            value = withContext(Dispatchers.IO) {
                runCatching { pm.getApplicationIcon(packageName).toBitmap(48, 48).asImageBitmap() }.getOrNull()
            }
        }
    }
    val icon = bitmap
    if (icon != null) Image(icon, contentDescription = null, modifier = Modifier.size(24.dp))
    else RuleAccentIcon(fallbackIcon)
}
@Composable
internal fun RuleDisclosure(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = stringResource(if (expanded) R.string.island_rule_details_shown else R.string.island_rule_details_hidden)
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { stateDescription = state }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RuleAccentIcon(icon)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    if (summary != null && !expanded) Text(summary,
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                RuleIcon(if (expanded) R.drawable.rounded_keyboard_arrow_up_24 else R.drawable.rounded_keyboard_arrow_down_24)
            }
            if (expanded) {
                HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                Column(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
internal fun RuleHelpDisclosure(title: String, vararg paragraphs: Int, icon: Int = R.drawable.rounded_help_24) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    RuleDisclosure(title, expanded, onToggle = { expanded = !expanded }, icon = icon) {
        paragraphs.forEach { TranslatableText(stringResId = it, style = MaterialTheme.typography.bodySmall) }
    }
}

private data class RuleViewChoice(val style: Presentation?)
private data class RuleOwnerViewChoice(val style: Presentation?, val visibility: OwnerVisibility = OwnerVisibility.INHERIT)

private enum class RuleHowDetails { NOTIFICATIONS, OWNER, OWNER_NOTIFICATIONS, EXCEPTIONS, PRIORITY }

private val RuleTargetSaver = Saver<RuleTarget, String>(
    save = {
        val normalized = it.copy(notificationText = null, providerItemId = it.providerItemId?.trim()?.takeIf(String::isNotEmpty))
        DisplayRule(normalized, Presentation.NORMAL).encode()
    },
    restore = { DisplayRule.read(it).singleOrNull()?.target },
)

private val RuleOptionsSaver = Saver<NotificationOptions, String>(
    save = { it.encode().orEmpty() },
    restore = { if (it.isEmpty()) NotificationOptions.Default else NotificationOptions.read(it) },
)

private val RuleExceptionsSaver = Saver<Set<VisibilityException>, Int>(
    save = { selected -> selected.fold(0) { mask, flag -> mask or (1 shl flag.ordinal) } },
    restore = { mask -> VisibilityException.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet() },
)

internal fun ruleStyleIcon(style: Presentation): Int = when (style) {
    Presentation.NORMAL -> R.drawable.rounded_visibility_24
    Presentation.EXPANDED -> R.drawable.rounded_arrows_outward_24
    Presentation.LINE -> R.drawable.rounded_screenshot_region_24
    Presentation.COMPACT, Presentation.COMPACT_INLINE -> R.drawable.rounded_notifications_unread_24
    Presentation.HIDDEN -> R.drawable.rounded_visibility_off_24
}

@Composable
internal fun RuleIcon(res: Int) {
    Icon(painterResource(res), contentDescription = null, modifier = Modifier.size(22.dp))
}

@Composable
private fun RuleChoiceTrigger(title: String, summary: String, icon: Int, onClick: () -> Unit) {
    val view = LocalView.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        onClick = { HapticUtil.performVirtualKeyHaptic(view); onClick() },
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RuleAccentIcon(icon)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    summary, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RuleIcon(R.drawable.rounded_arrow_forward_24)
        }
    }
}

@Composable
internal fun RuleAppChoice(
    title: String,
    choices: Map<String, String>,
    selected: String,
    icon: Int,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    RuleChoiceTrigger(title, choices[selected] ?: selected, icon) { open = true }
    if (open) RuleAppSingleSelectionSheet(title, choices, selected, { open = false }, onSelect)
}

@Composable
private fun RuleAppMultiChoice(
    title: String,
    choices: Map<String, String>,
    selected: Set<String>,
    icon: Int,
    restrictToChoices: Boolean = false,
    onSelect: (Set<String>) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    RuleChoiceTrigger(title, ruleSelectionSummary(selected, choices, ""), icon) { open = true }
    if (open) RuleAppMultiSelectionSheet(title, choices, selected, restrictToChoices, { open = false }, onSelect)
}

@Composable
internal fun <T : Any> RuleChoice(
    title: String,
    choices: Map<T, String>,
    selected: T,
    searchable: Boolean = false,
    icon: Int = R.drawable.rounded_filter_alt_24,
    optionsProvider: (@Composable (Map<T, String>) -> List<SelectionOption<T>>)? = null,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val view = LocalView.current
    RuleChoiceTrigger(title, choices[selected] ?: selected.toString(), icon) { open = true }
    if (!open) return
    val available = if (selected in choices) choices else choices + (selected to selected.toString())
    val options = optionsProvider?.invoke(available) ?: available.map { (value, label) ->
        SelectionOption(
            value = value,
            title = label,
            description = value.toString().takeIf { searchable && it.isNotEmpty() && choices.values.count { other -> other == label } > 1 },
            iconRes = ruleChoiceIcon(value, icon),
        )
    }
    NeslandChoiceSheet(
        title = title,
        options = options,
        selected = setOf(selected),
        style = SelectionStyle.SINGLE,
        onDismissRequest = { open = false },
        searchable = searchable || choices.size > 8,
        onChoose = { value -> onSelect(value); open = false },
    )

}

/** A small summary stays readable even when many apps are selected. */
@Composable
internal fun <T : Any> ruleSelectionSummary(
    selected: Set<T>,
    choices: Map<T, String>,
    allKey: T,
): String {
    if (selected.isEmpty()) return choices.getValue(allKey)
    val labels = selected.map { choices[it] ?: it.toString() }
    val first = labels.take(3).joinToString(", ")
    return if (labels.size <= 3) first else stringResource(R.string.island_rule_more_selected, first, labels.size - 3)
}

/** The unrestricted choice is exclusive. A draft is only committed on Done. */
@Composable
private fun <T : Any> RuleMultiChoice(
    title: String,
    choices: Map<T, String>,
    allKey: T,
    selected: Set<T>,
    searchable: Boolean = false,
    icon: Int = R.drawable.rounded_filter_alt_24,
    optionsProvider: (@Composable (Map<T, String>) -> List<SelectionOption<T>>)? = null,
    onSelect: (Set<T>) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val view = LocalView.current
    RuleChoiceTrigger(title, ruleSelectionSummary(selected, choices, allKey), icon) { open = true }
    if (!open) return
    var draft by remember { mutableStateOf(selected) }
    val available = remember(choices, selected) {
        choices + selected.filterNot { it in choices }.associateWith { it.toString() }
    }
    val options = optionsProvider?.invoke(available) ?: (
        listOf(SelectionOption(allKey, choices.getValue(allKey), iconRes = R.drawable.rounded_checklist_24)) + available.entries
            .filter { it.key != allKey }
            .map { SelectionOption(it.key, it.value, it.key.toString().takeIf { searchable }, ruleChoiceIcon(it.key, icon)) }
        )
    NeslandChoiceSheet(
        title = title,
        options = options,
        selected = draft.ifEmpty { setOf(allKey) },
        style = SelectionStyle.MULTIPLE,
        onDismissRequest = { open = false },
        searchable = searchable || options.size > 8,
        header = {
            TranslatableText(stringResId = R.string.island_rule_multi_help, style = MaterialTheme.typography.bodySmall)
            if (draft.isNotEmpty()) TranslatableText(stringResId = R.string.island_rule_selected_count, formatArgs = listOf(draft.size), style = MaterialTheme.typography.labelMedium)
        },
        onChoose = { value ->
            draft = when {
                value == allKey -> emptySet()
                value in draft -> draft - value
                else -> draft + value
            }
        },
        footer = {
            NeslandSelectionConfirmFooter(
                confirmLabel = stringResource(R.string.island_rule_selection_done),
                confirmLabelRes = R.string.island_rule_selection_done,
                onConfirm = { onSelect(draft); open = false },
            )
        },
    )

}

/** Typed display-rule values share the same small semantic glyphs as their setting triggers. */
private fun ruleChoiceIcon(value: Any, fallback: Int): Int = when (value) {
    is RuleViewChoice -> value.style?.let(::ruleStyleIcon) ?: R.drawable.rounded_sync_24
    is RuleOwnerViewChoice -> value.style?.let(::ruleStyleIcon) ?: ruleChoiceIcon(value.visibility, fallback)
    is Presentation -> ruleStyleIcon(value)
    is ScreenMode -> when (value) {
        ScreenMode.ALWAYS -> R.drawable.rounded_checklist_24
        ScreenMode.PORTRAIT, ScreenMode.WINDOWED_PORTRAIT -> R.drawable.rounded_crop_portrait_24
        ScreenMode.LANDSCAPE, ScreenMode.WINDOWED_LANDSCAPE -> R.drawable.rounded_landscape_24
        ScreenMode.FULLSCREEN, ScreenMode.FULL_PORTRAIT, ScreenMode.BOTH -> R.drawable.rounded_fullscreen_portrait_24
        ScreenMode.WINDOWED -> R.drawable.rounded_screenshot_region_24
    }
    is OwnerAppCondition -> when (value) {
        OwnerAppCondition.ANY -> R.drawable.rounded_checklist_24
        OwnerAppCondition.INSIDE -> R.drawable.rounded_smartphone_24
        OwnerAppCondition.OUTSIDE -> R.drawable.rounded_apps_24
    }
    is OwnerVisibility -> when (value) {
        OwnerVisibility.INHERIT -> R.drawable.rounded_sync_24
        OwnerVisibility.SHOW -> R.drawable.rounded_visibility_24
        OwnerVisibility.HIDE -> R.drawable.rounded_visibility_off_24
    }
    is NotificationGrouping -> when (value) {
        NotificationGrouping.DEFAULT -> R.drawable.rounded_sync_24
        NotificationGrouping.GROUP -> R.drawable.rounded_notifications_unread_24
        NotificationGrouping.SEPARATE -> R.drawable.rounded_notifications_24
    }
    is GroupIcon -> when (value) {
        GroupIcon.DEFAULT -> R.drawable.rounded_sync_24
        GroupIcon.APP -> R.drawable.rounded_apps_24
        GroupIcon.NOTIFICATION -> R.drawable.rounded_notifications_24
    }
    is ArrivalPulse -> when (value) {
        ArrivalPulse.DEFAULT -> R.drawable.rounded_sync_24
        ArrivalPulse.OFF -> R.drawable.rounded_visibility_off_24
        ArrivalPulse.GROUPS -> R.drawable.rounded_notifications_unread_24
        ArrivalPulse.INDIVIDUAL -> R.drawable.rounded_notifications_24
        ArrivalPulse.ALL -> R.drawable.rounded_flash_on_24
    }
    is NotificationLayout -> when (value) {
        NotificationLayout.DEFAULT -> R.drawable.rounded_sync_24
        NotificationLayout.INDIVIDUAL -> R.drawable.rounded_notifications_24
        NotificationLayout.GROUPED -> R.drawable.rounded_notifications_unread_24
        NotificationLayout.GROUPS_ONLY -> R.drawable.rounded_widgets_24
    }
    is NotificationTextField -> when (value) {
        NotificationTextField.TITLE -> R.drawable.rounded_view_headline_24
        NotificationTextField.BODY -> R.drawable.rounded_mobile_text_24
        NotificationTextField.TITLE_OR_BODY -> R.drawable.rounded_checklist_24
    }
    is NotificationTextMatch -> when (value) {
        NotificationTextMatch.CONTAINS -> R.drawable.rounded_filter_alt_24
        NotificationTextMatch.EXACT -> R.drawable.rounded_search_check_2_24
    }
    is ProviderSurface -> when (value) {
        ProviderSurface.PILL -> R.drawable.rounded_notifications_unread_24
        ProviderSurface.LINE -> R.drawable.rounded_screenshot_region_24
        ProviderSurface.EXPANDED -> R.drawable.rounded_arrows_outward_24
        ProviderSurface.BRIEF -> R.drawable.rounded_widgets_24
    }
    else -> fallback
}