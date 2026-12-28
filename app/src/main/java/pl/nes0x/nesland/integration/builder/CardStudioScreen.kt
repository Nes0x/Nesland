package pl.nes0x.nesland.integration.builder
import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import pl.nes0x.taskerislandintegration.design.HostOutlinedButton

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import pl.nes0x.taskerislandintegration.translation.translationContextAction
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.ui.navigation.Destinations
import pl.nes0x.nesland.ui.shell.NeslandTab
import pl.nes0x.taskerislandintegration.builder.BuilderLink
import pl.nes0x.taskerislandintegration.builder.LocalBuilderFieldModifier
import pl.nes0x.taskerislandintegration.builder.rememberBuilderFormScroll
import pl.nes0x.taskerislandintegration.builder.LocalBuilderIntensity
import pl.nes0x.islandkit.cards.configuration.CardHaptics
import com.sameerasw.essentials.ui.components.sliders.ConfigSliderItem
import com.sameerasw.essentials.ui.modifiers.linkTarget
import com.sameerasw.essentials.ui.modifiers.highlight
import pl.nes0x.taskerislandintegration.builder.resolveBuilderOptionLink
import pl.nes0x.taskerislandintegration.design.LocalHostBuilderContextActions
import pl.nes0x.taskerislandintegration.design.HostBuilderContextAction
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import pl.nes0x.nesland.ui.design.NeslandSelectionSheetFrame
import pl.nes0x.nesland.ui.design.NeslandSelectionRow
import pl.nes0x.nesland.ui.design.NeslandSelectionIcon
import pl.nes0x.nesland.ui.design.elementModeSelectionIcon
import pl.nes0x.nesland.ui.design.SelectionStyle
import com.sameerasw.essentials.ui.core.cards.MessageSeverity
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.utils.HapticUtil
import kotlinx.coroutines.launch
import pl.nes0x.islandkit.cards.configuration.CardCommand
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.islandkit.cards.configuration.SurfaceButton
import pl.nes0x.islandkit.cards.configuration.SurfaceRow
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.configurationMessage
import pl.nes0x.islandkit.cards.configuration.validation.modeLabelResource
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.cards.CardExport
import pl.nes0x.nesland.integration.cards.CardLibrary
import pl.nes0x.nesland.integration.cards.CardProject
import pl.nes0x.nesland.integration.diagnostics.CardDiagnosticsActivity
import pl.nes0x.nesland.integration.host.IslandDelivery
import pl.nes0x.nesland.integration.host.NeslandInProcessHostAdapter
import pl.nes0x.nesland.integration.preview.LocalNativePreviewPreferences
import pl.nes0x.nesland.integration.preview.NeslandEnginePreviewRenderer
import pl.nes0x.nesland.integration.preview.rememberNativePlacementDefaults
import pl.nes0x.nesland.integration.preview.rememberPreviewPreferences
import pl.nes0x.nesland.ui.design.NeslandDialog
import pl.nes0x.nesland.ui.design.NeslandDialogPrimaryButton
import pl.nes0x.nesland.ui.design.NavigationSwipePreference
import pl.nes0x.nesland.ui.design.rememberNavigationSwipeEnabled
import pl.nes0x.taskerislandintegration.builder.BuilderBackAction
import pl.nes0x.taskerislandintegration.builder.BuilderDock
import pl.nes0x.taskerislandintegration.builder.BuilderLayout
import pl.nes0x.taskerislandintegration.builder.builderBackAction
import pl.nes0x.taskerislandintegration.builder.builderSteps
import pl.nes0x.taskerislandintegration.builder.BuilderBasicsContent
import pl.nes0x.taskerislandintegration.builder.BuilderDialog
import pl.nes0x.taskerislandintegration.builder.BuilderExport
import pl.nes0x.taskerislandintegration.builder.BuilderOptions
import pl.nes0x.taskerislandintegration.builder.BuilderState
import pl.nes0x.taskerislandintegration.builder.DraftImport
import pl.nes0x.taskerislandintegration.builder.LocalBuilderHapticTest
import pl.nes0x.taskerislandintegration.builder.LocalBuilderHapticBlock
import pl.nes0x.taskerislandintegration.builder.LocalBuilderPresentationBlocks
import pl.nes0x.taskerislandintegration.builder.LocalBuilderOrderEditor
import pl.nes0x.taskerislandintegration.builder.LocalNativePlacementDefaults
import pl.nes0x.taskerislandintegration.builder.afterSendLineHint
import pl.nes0x.taskerislandintegration.builder.builderStepSwipe
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderFeedback
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderFeedbackDialog
import pl.nes0x.taskerislandintegration.builder.feedback.BuilderOperationFeedback
import pl.nes0x.taskerislandintegration.builder.groupConflicts
import pl.nes0x.taskerislandintegration.builder.visibilityConflict

private data class StudioDraft(
    val mode: String,
    val fields: IslandConfiguration,
    val buttons: List<SurfaceButton>,
    val rows: List<SurfaceRow>,
)

private sealed interface StudioReplacement {
    data class Reset(val mode: String) : StudioReplacement
    data class Load(val draft: DraftImport, val template: Boolean) : StudioReplacement
}

/** Retain incomplete fields, imported JSON and the original dirty baseline across activity recreation. */
private class StudioSession : androidx.lifecycle.ViewModel() {
    val state = BuilderState().apply {
        hapticsEnabled = true
        nativePresentationEnabled = true
        NeslandBuilderDefaults.reset(this, CardKind.ITEM.wire)
    }
    fun snapshot() = StudioDraft(state.mode, state.values.toMap(), state.buttons.toList(), state.rows.toList())
    var baseline by mutableStateOf(snapshot())
    var pending by mutableStateOf<StudioReplacement?>(null)
    var importText by mutableStateOf("")
    var saveName by mutableStateOf("")
    var importError by mutableStateOf<String?>(null)
    var openedInitial by mutableStateOf(false)
    var invalidInitial by mutableStateOf(false)
}

/** Native draft, preview and delivery inside the shared Island Kit editor. */
@Composable
fun CardStudioScreen(
    initialJson: String? = null,
    onClose: () -> Unit,
    onSave: ((IslandConfiguration) -> Unit)? = null,
    embedded: Boolean = false,
    isActive: Boolean = true,
    linkDestination: BuilderLink? = null,
    onLinkHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val session = if (embedded) androidx.lifecycle.viewmodel.compose.viewModel<StudioSession> { StudioSession() }
        else remember(initialJson) { StudioSession() }
    val studioState = session.state
    val library = remember(context) { CardLibrary(context) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var dialog by studioState::activeDialog
    var pending by session::pending
    var invalidInitial by session::invalidInitial
    var leaveDialog by rememberSaveable { mutableStateOf(false) }
    var previewExpanded by rememberSaveable { mutableStateOf(false) }
    var previewEvent by remember { mutableStateOf<String?>(null) }
    var importText by session::importText
    var saveName by session::saveName
    var results by remember { mutableStateOf<List<BuilderOperationFeedback>>(emptyList()) }
    var resultSequence by remember { mutableStateOf(0L) }
    var libraryRevision by remember { mutableIntStateOf(0) }
    var highlightedField by remember { mutableStateOf<String?>(null) }
    var focusedOption by rememberSaveable(studioState.mode) { mutableStateOf<String?>(null) }
    var focusedSubgroup by rememberSaveable(studioState.mode) { mutableStateOf<Int?>(null) }
    val formScroll = rememberBuilderFormScroll(studioState.mode, step, focusedOption, focusedSubgroup)
    val formStateHolder = rememberSaveableStateHolder()

    fun report(text: String, warn: Boolean = false) {
        resultSequence += 1
        results = (listOf(BuilderOperationFeedback(resultSequence, listOf(text), warn)) + results).take(8)
    }

    val rules = studioState.rules()
    val configuration = remember(rules) { rules.payload() }
    val configurationJson by remember(studioState) { derivedStateOf { studioState.json().toString() } }
    // Include hidden fields and incomplete rows. Export filtering is not a dirty-state check.
    val draftSnapshot by remember(studioState) {
        derivedStateOf {
            session.snapshot()
        }
    }
    var baseline by session::baseline
    var openedInitial by session::openedInitial
    var importError by session::importError
    // Keep the draft and scroll state, not the hidden form, preview collectors or test timers.
    if (!isActive) return
    val builderSwipeEnabled = rememberNavigationSwipeEnabled(NavigationSwipePreference.CREATOR)
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val dirty = draftSnapshot != baseline
    val mode = studioState.mode
    val dependencies = rememberNativeBuilderDependencies(rules)
    val previewConfiguration = nativeBuilderPreviewConfiguration(mode, configuration, dependencies.presentation.line == null)
    val entryMode = mode != CardCommand.MODE
    val steps = builderSteps(entryMode)
    val currentStep = if (step in steps) step else steps.first()
    val previousStep = steps.getOrNull(steps.indexOf(currentStep) - 1)
    val nextStep = steps.getOrNull(steps.indexOf(currentStep) + 1)
    val errors = remember(context, LocalConfiguration.current.locales, rules) { studioState.errors(context, rules) }
    val canExport = errors.isEmpty() && studioState.unsupported.isEmpty()

    val problems = buildList {
        if (studioState.unsupported.isNotEmpty()) {
            add(context.getString(R.string.card_studio_unsupported, studioState.unsupported.joinToString()))
        }
        addAll(errors)
    }.distinct()
    val displayNotes = buildList {
        visibilityConflict(mode, configuration)?.let { add(context.getString(it)) }
        rules.schema.groups.forEach { group ->
            groupConflicts(group.title, configuration, rules).forEach { add(context.getString(it)) }
        }
    }.filter { it !in problems }.distinct()
    val tipNotes = buildList {
        if (mode == CardKind.ITEM.wire && dependencies.presentation.line == null) afterSendLineHint(configuration, rules)?.let { add(context.getString(it)) }
    }.filter { it !in problems && it !in displayNotes }.distinct()
    val feedback = BuilderFeedback(
        problems = problems,
        display = displayNotes,
        tips = tipNotes,
        results = results,
    )

    fun markClean() {
        baseline = draftSnapshot
    }

    fun goTo(target: Int) {
        highlightedField = null
        focusedOption = null
        focusedSubgroup = null
        previewEvent = null
        step = target
    }

    fun replaceDraft(replacement: StudioReplacement) {
        when (replacement) {
            is StudioReplacement.Reset -> NeslandBuilderDefaults.reset(studioState, replacement.mode)
            is StudioReplacement.Load -> {
                studioState.applyImport(replacement.draft)
                studioState.values.remove("token")
                if (replacement.template) {
                    studioState.values.putAll(NeslandBuilderDefaults.missingTemplateFields(studioState.mode, studioState.values))
                }
                report(context.getString(R.string.card_studio_imported))
            }
        }
        pending = null
        dialog = BuilderDialog.Closed
        invalidInitial = false
        importError = null
        previewExpanded = false
        goTo(0)
        markClean()
    }

    fun requestReplacement(replacement: StudioReplacement) {
        if (dirty) pending = replacement else replaceDraft(replacement)
    }

    fun applyDocument(text: String, template: Boolean = false, existing: Boolean = false) {
        runCatching {
            DraftImport.parse(context, text, nativePresentationEnabled = true).also {
                // Existing profiles remain editable even when a literal needs correction.
                if (!existing) it.validate(context, nativePresentationEnabled = true)
            }
        }.onSuccess { draft ->
            requestReplacement(StudioReplacement.Load(draft, template))
        }.onFailure {
            val message = it.configurationMessage(context, R.string.card_studio_import_failed)
            if (existing || dialog == BuilderDialog.Import) {
                invalidInitial = invalidInitial || existing
                importText = text
                importError = message
                dialog = BuilderDialog.Import
            }
            report(message, warn = true)
        }
    }

    fun closeImport() {
        dialog = BuilderDialog.Closed
        importError = null
        if (invalidInitial) onClose()
    }

    fun copyText(text: String, copied: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        runCatching { requireNotNull(clipboard).setPrimaryClip(ClipData.newPlainText(context.getString(R.string.ux_clipboard_item), text)) }
            .onSuccess { report(copied) }
            .onFailure { report(context.getString(R.string.studio_copy_failed), warn = true) }
    }

    fun shareText(text: String) {
        val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        runCatching { context.startActivity(Intent.createChooser(share, context.getString(R.string.card_studio_share))) }
            .onFailure { report(context.getString(R.string.studio_share_failed), warn = true) }
    }

    fun testOnIsland() {
        if (!canExport) {
            report(problems.first(), warn = true)
            return
        }

        runCatching { NeslandInProcessHostAdapter.handle(context, configuration) }
            .onSuccess { result ->
                val warn = result.delivery != IslandDelivery.SENT && result.delivery != IslandDelivery.STAGED ||
                    result.followUp?.let { it != IslandDelivery.SENT } == true
                val message = if (mode == CardKind.ATTACH.wire && result.delivery == IslandDelivery.SENT)
                    context.getString(R.string.card_studio_test_attach) else result.message(context)
                report(message, warn)
            }
            .onFailure { report(it.configurationMessage(context, R.string.card_studio_test_failed), warn = true) }
    }

    fun saveProject() {
        val name = saveName.trim().ifEmpty { mode }
        runCatching {
            library.save(name, mode, configurationJson)
        }.onSuccess {
            dialog = BuilderDialog.Closed
            libraryRevision++
            markClean()
            report(context.getString(R.string.card_studio_saved))
        }.onFailure { report(it.configurationMessage(context, R.string.card_studio_save_failed), warn = true) }
    }

    fun focusOptions(option: String?, subgroup: Int?) {
        highlightedField = null
        focusedOption = option
        focusedSubgroup = subgroup
    }

    val hasPreview = entryMode
    val backAction = builderBackAction(
        focusedOption = focusedOption,
        focusedSubgroup = focusedSubgroup,
        hasPreview = hasPreview,
        previewExpanded = previewExpanded,
        previousStep = previousStep,
    )
    val canGoBack = backAction != BuilderBackAction.Exit

    fun requestExit() {
        if (dirty) leaveDialog = true else onClose()
    }

    fun backStep() {
        when (
            builderBackAction(
                focusedOption = focusedOption,
                focusedSubgroup = focusedSubgroup,
                hasPreview = hasPreview,
                previewExpanded = previewExpanded,
                previousStep = previousStep,
            )
        ) {
            BuilderBackAction.OptionSubgroup -> focusOptions(focusedOption, null)
            BuilderBackAction.OptionList -> focusOptions(null, null)
            BuilderBackAction.CollapsePreview -> previewExpanded = false
            BuilderBackAction.PreviousStep -> previousStep?.let(::goTo)
            BuilderBackAction.Exit -> requestExit()
        }
    }

    PredictiveBackAction(
        enabled = isActive && dialog == BuilderDialog.Closed && pending == null && !leaveDialog,
    ) { backStep() }

    LaunchedEffect(initialJson) {
        if (!openedInitial) {
            openedInitial = true
            initialJson?.takeIf { it.isNotBlank() }?.let { applyDocument(it, existing = true) }
        }
    }

    LaunchedEffect(linkDestination, dialog, pending, leaveDialog) {
        val link = linkDestination ?: return@LaunchedEffect
        if (dialog != BuilderDialog.Closed || pending != null || leaveDialog) return@LaunchedEffect
        val target = link.resolve(studioState, rules)
        val nested = target != null && (target.groups.isNotEmpty() || target.category != null)
        val focus = target?.takeIf { nested }?.let { resolveBuilderOptionLink(studioState, rules, it) }
        if (target == null || target.step !in steps || (nested && focus == null)) {
            android.widget.Toast.makeText(context, R.string.deep_link_unsupported, android.widget.Toast.LENGTH_LONG).show()
        } else {
            goTo(target.step)
            if (focus != null) focusOptions(focus.section, focus.subgroup)
            highlightedField = link.field
            if (link.field == null && currentStep == target.step && focus == null) formScroll.scrollTo(0)
        }
        onLinkHandled()
    }

    CompositionLocalProvider(
        LocalNativePreviewPreferences provides rememberPreviewPreferences(),
        LocalBuilderFieldModifier provides { field ->
            if (field == highlightedField) Modifier.highlight(enabled = true) else Modifier
        },
        LocalHostBuilderContextActions provides { key, label ->
            val target = BuilderLink.forControl(key)
            val translation = translationContextAction(label)
            val copy = if (embedded && target != null) HostBuilderContextAction(
                title = stringResource(R.string.action_copy_link),
                icon = { Icon(painterResource(R.drawable.rounded_link_24), contentDescription = null) },
                onClick = { Destinations.copyLink(context, DeepLinkTarget.Shell(NeslandTab.BUILDER, target.key)) },
            ) else null
            listOfNotNull(copy, translation)
        },
    ) {
        BuilderLayout(
            step = currentStep,
            hasPreview = entryMode,
            onStep = { target ->
                HapticUtil.performUIHaptic(view)
                goTo(target)
            },
            formScroll = formScroll,
            expanded = previewExpanded,
            onExpand = { previewExpanded = it },
            feedback = feedback,
            highlightEnabled = dialog == BuilderDialog.Closed,
            onFeedback = { dialog = BuilderDialog.Feedback },
            modifier = Modifier.builderStepSwipe(
                previousStep = previousStep,
                nextStep = nextStep,
                enabled = builderSwipeEnabled && isActive && !imeVisible && dialog == BuilderDialog.Closed && pending == null && !leaveDialog,
                rejectLongPress = true,
            ) { target ->
                if (focusedOption != null && target == previousStep) backStep() else goTo(target)
            },
            headerLeading = if (embedded) null else {
                {
                    IconButton(onClick = ::backStep) {
                        Icon(
                            painter = painterResource(R.drawable.rounded_arrow_back_24),
                            contentDescription = stringResource(KitR.string.builder_back),
                        )
                    }
                }
            },
            headerActions = {
                IconButton(modifier = Modifier.whatsNewSetting(WhatsNewRegistry.BUILDER_DIAGNOSTICS, WhatsNewRegistry.BUILDER), onClick = {
                    context.startActivity(Intent(context, CardDiagnosticsActivity::class.java))
                }) {
                    Icon(
                        painter = painterResource(R.drawable.rounded_monitor_heart_24),
                        contentDescription = stringResource(R.string.card_diag_title),
                    )
                }
            },
            optionsModifier = Modifier.whatsNewSetting(WhatsNewRegistry.BUILDER_OPTIONS, WhatsNewRegistry.BUILDER),
            previewModifier = Modifier.whatsNewSetting(WhatsNewRegistry.BUILDER_PREVIEW, WhatsNewRegistry.BUILDER),
            dock = {
                BuilderDock(
                    canGoBack = canGoBack,
                    nextLabelRes = when {
                        nextStep != null -> KitR.string.builder_next
                        onSave != null -> R.string.action_save
                        entryMode -> R.string.card_studio_save_action
                        else -> R.string.card_studio_copy_extra
                    },
                    nextEnabled = nextStep != null || canExport,
                    onExit = ::requestExit,
                    onBack = ::backStep,
                    onTest = ::testOnIsland,
                    onNext = {
                        when {
                            nextStep != null -> goTo(nextStep)
                            onSave != null -> onSave(configuration)
                            entryMode -> { saveName = ""; dialog = BuilderDialog.Save }
                            else -> copyText(
                                "json:" + CardExport.compact(configuration),
                                context.getString(R.string.card_studio_copied),
                            )
                        }
                    },
                )
            },
            preview = { modifier, maxHeight, scroll ->
                BuilderPreviewPanel(
                    modifier = modifier,
                    model = BuilderPreviewModel(mode, previewConfiguration, previewExpanded, previewEvent, feedback, maxHeight),
                    actions = BuilderPreviewActions(
                        onExpandedChange = { previewExpanded = it },
                        onPreviewEvent = { previewEvent = it },
                        onOpenFeedback = { dialog = BuilderDialog.Feedback },
                    ),
                    scrollState = scroll,
                )
            },
        ) {
            CompositionLocalProvider(
                LocalBuilderPresentationBlocks provides dependencies.presentation,
                LocalBuilderIntensity provides { field, enabled, intensity, onChange ->
                    val target = BuilderLink.forControl(field)?.takeIf { embedded }
                    ConfigSliderItem(
                        title = stringResource(KitR.string.builder_haptic_intensity, intensity),
                        titleRes = KitR.string.builder_haptic_intensity,
                        showValue = false,
                        enabled = enabled,
                        value = intensity.toFloat(),
                        onValueChange = { onChange(it.toInt()) },
                        valueRange = CardHaptics.INTENSITY_MIN.toFloat()..CardHaptics.INTENSITY_MAX.toFloat(),
                        increment = 10f,
                        steps = 8,
                        modifier = if (target != null) Modifier.linkTarget(DeepLinkTarget.Shell(NeslandTab.BUILDER, target.key)) else Modifier,
                    )
                },
                LocalBuilderHapticTest provides { request -> BuilderHapticTestButton(request) },
                LocalBuilderHapticBlock provides dependencies.haptics,
                LocalBuilderOrderEditor provides { request -> BuilderOrderEditor(request) },
                LocalNativePlacementDefaults provides rememberNativePlacementDefaults(),
            ) {
                formStateHolder.SaveableStateProvider(currentStep) {
                    when (currentStep) {
                        0 -> BuilderBasicsContent(
                            builderState = studioState,
                            rules = rules,
                            previewRenderer = NeslandEnginePreviewRenderer,
                            onSelect = { action ->
                                when (action) {
                                    BuilderDialog.Reset -> requestReplacement(StudioReplacement.Reset(studioState.mode))
                                    BuilderDialog.Import -> {
                                        importText = ""
                                        importError = null
                                        dialog = action
                                    }
                                    else -> dialog = action
                                }
                            },
                            onChangeMode = { requestReplacement(StudioReplacement.Reset(it)) },
                        )
                        1 -> {
                            BuilderOptions(
                                builderState = studioState,
                                rules = rules,
                                focused = focusedOption,
                                focusedSubgroup = focusedSubgroup,
                                supportsExtended = true,
                                extendedFields = emptySet(),
                                previewRenderer = NeslandEnginePreviewRenderer,
                                onFocus = ::focusOptions,
                            )
                        }
                        2 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            BuilderExport(
                                builderState = studioState,
                                rules = rules,
                                hostDescription = stringResource(R.string.card_studio_host_description),
                                canExport = canExport,
                                onJsonCopy = {
                                    copyText(
                                        CardExport.pretty(configuration, studioState.json(configuration)),
                                        context.getString(R.string.card_studio_copied),
                                    )
                                },
                                extensionContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TranslatableText(stringResId = R.string.card_studio_export_actions,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        if (entryMode && onSave != null) {
                                            HostOutlinedButton(
                                                labelRes = R.string.card_studio_save_library,
                                                onClick = { saveName = ""; dialog = BuilderDialog.Save },
                                                enabled = canExport,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        HostOutlinedButton(
                                            labelRes = R.string.card_studio_library_title,
                                            onClick = { dialog = BuilderDialog.Library },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        if (entryMode || onSave != null) {
                                            HostOutlinedButton(
                                                labelRes = R.string.card_studio_copy_extra,
                                                onClick = {
                                                    copyText(
                                                        "json:" + CardExport.compact(configuration),
                                                        context.getString(R.string.card_studio_copied),
                                                    )
                                                },
                                                enabled = canExport,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        HostOutlinedButton(
                                            labelRes = R.string.card_studio_share,
                                            onClick = {
                                                shareText(CardExport.pretty(configuration, studioState.json(configuration)))
                                            },
                                            enabled = canExport,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (dialog == BuilderDialog.Feedback) {
        BuilderFeedbackDialog(
            feedback = feedback,
            unsupportedFields = studioState.unsupported,
            hasRejectedSource = studioState.rejectedSource != null,
            connectionHelp = false,
            integrationHelp = false,
            onCorrectJson = { dialog = BuilderDialog.Import },
            onAcknowledgeUnknown = { studioState.acknowledgeUnknown() },
            close = { dialog = BuilderDialog.Closed },
        )
    }

    if (dialog == BuilderDialog.Import) {
        NeslandDialog(
            onDismissRequest = ::closeImport,
            title = { TranslatableText(stringResId = R.string.card_studio_import_title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TranslatableText(stringResId = R.string.card_studio_import_hint, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it; importError = null },
                        isError = importError != null,
                        supportingText = if (importError != null) { { Text(importError.orEmpty()) } } else null,
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                NeslandDialogPrimaryButton(
                    modifier = Modifier.translationEditTarget(R.string.card_studio_import_action),
                    enabled = importText.isNotBlank(),
                    onClick = { applyDocument(importText) },
                ) { Text(stringResource(R.string.card_studio_import_action)) }
            },
            dismissButton = {
                TextButton(
                    modifier = Modifier.translationEditTarget(R.string.card_studio_import_library),
                    enabled = importText.isNotBlank(),
                    onClick = {
                        runCatching { library.importJson(importText) }
                            .onSuccess { added ->
                                closeImport()
                                libraryRevision++
                                report(context.getString(R.string.card_studio_library_added, added.size))
                            }
                            .onFailure {
                                importError = it.configurationMessage(context, R.string.card_studio_import_failed)
                                report(requireNotNull(importError), warn = true)
                            }
                    },
                ) { Text(stringResource(R.string.card_studio_import_library)) }
            },
        )
    }

    if (dialog == BuilderDialog.Save) {
        NeslandDialog(
            onDismissRequest = { dialog = BuilderDialog.Closed },
            title = { TranslatableText(stringResId = R.string.card_studio_save_title) },
            text = {
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it },
                    label = { TranslatableText(stringResId = R.string.card_studio_save_hint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(R.string.card_studio_save_action), onClick = ::saveProject, enabled = saveName.isNotBlank()) { Text(stringResource(R.string.card_studio_save_action)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.translationEditTarget(R.string.card_studio_close), onClick = { dialog = BuilderDialog.Closed }) { Text(stringResource(R.string.card_studio_close)) }
            },
        )
    }

    if (dialog == BuilderDialog.Library) {
        NeslandSelectionSheetFrame(
            title = stringResource(R.string.card_studio_library_title),
            titleRes = R.string.card_studio_library_title,
            onDismissRequest = { dialog = BuilderDialog.Closed },
            fullHeight = true,
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibraryList(
                        library = library,
                        revision = libraryRevision,
                        onOpen = { project -> applyDocument(project.json) },
                        onDelete = { project ->
                            library.delete(project.identifier)
                            libraryRevision++
                        },
                    )
                    OutlinedButton(
                        onClick = {
                            importText = ""
                            dialog = BuilderDialog.Import
                        },
                        modifier = Modifier.translationEditTarget(R.string.card_studio_import_title).fillMaxWidth(),
                    ) { Text(stringResource(R.string.card_studio_import_title)) }
                }
            }
        }
    }

    if (dialog == BuilderDialog.Templates) {
        NativeTemplatePicker(
            mode = mode,
            onDismiss = { dialog = BuilderDialog.Closed },
            onLoad = { json -> applyDocument(json, template = true) },
            profileContent = {
                LibraryList(
                    library = library,
                    revision = libraryRevision,
                    onOpen = { project -> applyDocument(project.json) },
                    onDelete = { project ->
                        library.delete(project.identifier)
                        libraryRevision++
                    },
                )
            },
        )
    }

    pending?.let { replacement ->
        NeslandDialog(
            severity = MessageSeverity.Warning,
            onDismissRequest = { pending = null },
            title = { TranslatableText(stringResId = R.string.island_discard_title) },
            text = { TranslatableText(stringResId = R.string.island_discard_desc) },
            confirmButton = {
                NeslandDialogPrimaryButton(modifier = Modifier.translationEditTarget(R.string.island_discard_action), destructive = true, onClick = { replaceDraft(replacement) }) { Text(stringResource(R.string.island_discard_action)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.translationEditTarget(R.string.island_discard_stay), onClick = { pending = null }) { Text(stringResource(R.string.island_discard_stay)) }
            },
        )
    }

    if (leaveDialog) {
        NeslandDialog(
            severity = MessageSeverity.Warning,
            onDismissRequest = { leaveDialog = false },
            title = { TranslatableText(stringResId = R.string.card_studio_leave_title) },
            text = { TranslatableText(stringResId = R.string.card_studio_leave_desc) },
            confirmButton = {
                NeslandDialogPrimaryButton(
                    modifier = Modifier.translationEditTarget(R.string.card_studio_leave_exit),
                    destructive = true,
                    onClick = {
                        leaveDialog = false
                        onClose()
                    },
                ) { Text(stringResource(R.string.card_studio_leave_exit)) }
            },
            dismissButton = {
                TextButton(modifier = Modifier.translationEditTarget(R.string.card_studio_leave_stay), onClick = { leaveDialog = false }) { Text(stringResource(R.string.card_studio_leave_stay)) }
            },
        )
    }
}

@Composable
private fun LibraryList(
    library: CardLibrary,
    revision: Int,
    onOpen: (CardProject) -> Unit,
    onDelete: (CardProject) -> Unit,
) {
    val projects = remember(revision) { library.list() }
    if (projects.isEmpty()) {
        TranslatableText(stringResId = R.string.card_studio_library_empty,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    projects.forEach { project ->
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val kindLabel = modeLabelResource(project.kind)
            NeslandSelectionRow(
                title = project.name,
                description = if (kindLabel != null) stringResource(kindLabel) else project.kind,
                selected = false,
                style = SelectionStyle.ACTION,
                leading = { NeslandSelectionIcon(elementModeSelectionIcon(project.kind)) },
                modifier = Modifier.weight(1f),
                onClick = { onOpen(project) },
            )
            TextButton(modifier = Modifier.translationEditTarget(R.string.card_studio_delete), onClick = { onDelete(project) }) { Text(stringResource(R.string.card_studio_delete)) }
        }
    }
}
