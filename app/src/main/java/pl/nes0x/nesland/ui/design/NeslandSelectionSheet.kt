package pl.nes0x.nesland.ui.design

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import pl.nes0x.taskerislandintegration.design.HostActionTarget
import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.registry.normalizeSettingSearch
import com.sameerasw.essentials.ui.core.controls.Switch
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheet
import com.sameerasw.essentials.ui.core.sheets.EssentialsBottomSheetDefaults
import com.sameerasw.essentials.ui.theme.cardListItemColors
import com.sameerasw.essentials.utils.HapticUtil
import pl.nes0x.nesland.R

internal enum class SelectionStyle { SINGLE, MULTIPLE, ACTION }

internal data class SelectionOption<T : Any>(
    val value: T,
    val title: String,
    val description: String? = null,
    @DrawableRes val iconRes: Int? = null,
    val enabled: Boolean = true,
    val section: SelectionSection? = null,
    val searchKeywords: String = "",
    @StringRes val titleRes: Int? = null,
    @StringRes val descriptionRes: Int? = null,
)

/** Resolve labels for display and retain their identity for the shared translation menu. */
@Composable
internal fun <T : Any> resourceSelectionOption(
    value: T,
    @StringRes titleRes: Int,
    @StringRes descriptionRes: Int? = null,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
    section: SelectionSection? = null,
    searchKeywords: String = "",
): SelectionOption<T> = SelectionOption(
    value, stringResource(titleRes), descriptionRes?.let { stringResource(it) },
    iconRes, enabled, section, searchKeywords, titleRes, descriptionRes,
)

/** A section is presentation only: a subdued group is still selectable and editable. */
internal data class SelectionSection(@StringRes val titleRes: Int, val subdued: Boolean = false)

/** Keep headings, section ordering and dimming identical for navigation and selection lists. */
internal fun <T : Any> LazyListScope.selectionSectionRows(
    section: SelectionSection?,
    rows: List<T>,
    key: (T) -> Any,
    row: @Composable (Int, Int, T, Modifier) -> Unit,
) {
    if (rows.isEmpty()) return
    if (section != null) {
        item(key = "selection-section:" + section.titleRes) {
            TranslatableText(
                section.titleRes,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
            )
        }
    }
    itemsIndexed(rows, key = { _, value -> key(value) }) { index, value ->
        val appearance = if (section?.subdued == true) Modifier.alpha(0.7f) else Modifier
        row(index, rows.size, value, appearance)
    }
}

/** One card row for option pickers, app pickers and automation catalogs. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NeslandSelectionRow(
    title: String,
    selected: Boolean,
    style: SelectionStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    @StringRes titleRes: Int? = null,
    @StringRes descriptionRes: Int? = null,
    titleAdornment: (@Composable () -> Unit)? = null,
) {
    val view = LocalView.current
    val click = {
        HapticUtil.performVirtualKeyHaptic(view)
        onClick()
    }
    val shape = if (selected) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large
    val base = modifier.fillMaxWidth().clip(shape)
    val content: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title,
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            titleAdornment?.invoke()
        }
    }
    val supporting: (@Composable () -> Unit)? = if (!description.isNullOrBlank()) {
        { Text(description,
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    } else null
    val trailing: (@Composable () -> Unit)? = when (style) {
        SelectionStyle.MULTIPLE -> ({ Switch(selected, onCheckedChange = null, enabled = enabled) })
        SelectionStyle.SINGLE -> ({
            if (selected) Icon(
                painterResource(R.drawable.rounded_check_24), null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp),
            ) else Spacer(Modifier.size(24.dp))
        })
        SelectionStyle.ACTION -> ({
            Icon(painterResource(R.drawable.rounded_chevron_right_24), null, modifier = Modifier.size(24.dp))
        })
    }
    HostActionTarget(titleRes, modifier = base, descriptionRes = descriptionRes) { target ->
        if (style == SelectionStyle.ACTION) {
            ListItem(
                onClick = click,
                enabled = enabled,
                modifier = target,
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = leading,
                supportingContent = supporting,
                trailingContent = trailing,
                colors = cardListItemColors(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                content = { content() },
            )
        } else {
            ListItem(
                checked = selected && enabled,
                onCheckedChange = { click() },
                enabled = enabled,
                modifier = target.then(if (style == SelectionStyle.SINGLE) Modifier.semantics {
                    this.selected = selected
                    role = Role.RadioButton
                } else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = leading,
                supportingContent = supporting,
                trailingContent = trailing,
                colors = cardListItemColors(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                content = { content() },
            )
        }
    }
}

/** Shared bottom sheet frame. A short list stays compact; long lists and catalogs fill the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NeslandSelectionSheetFrame(
    title: String,
    onDismissRequest: () -> Unit,
    fullHeight: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    titleAction: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    listModifier: Modifier = Modifier,
    canDismiss: Boolean = true,
    onBack: (() -> Unit)? = null,
    @StringRes titleRes: Int? = null,
    content: LazyListScope.(Dp) -> Unit,
) {
    val mayDismiss by rememberUpdatedState(canDismiss)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { value -> value != SheetValue.Hidden || mayDismiss },
    )
    EssentialsBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        insetContent = false,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = onBack == null),
    ) {
        // Use the sheet dialog dispatcher rather than the underlying Activity's dispatcher.
        val dialogOwner = LocalView.current.findViewTreeOnBackPressedDispatcherOwner()
        if (dialogOwner != null) {
            CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides dialogOwner) {
                BackHandler(enabled = onBack != null) { onBack?.invoke() }
            }
        } else {
            BackHandler(enabled = onBack != null) { onBack?.invoke() }
        }
        Column(Modifier.fillMaxWidth().then(if (fullHeight) Modifier.fillMaxSize() else Modifier)) {
            BoxWithConstraints(Modifier.weight(1f, fill = fullHeight).fillMaxWidth().padding(horizontal = 16.dp).testTag("nesland_selection_sheet")) {
                val width = maxWidth
                LazyColumn(
                    state = listState,
                    modifier = listModifier.fillMaxWidth(),
                    contentPadding = if (footer != null) PaddingValues(top = EssentialsBottomSheetDefaults.TopInset)
                    else EssentialsBottomSheetDefaults.contentPadding(),
                ) {
                    item(key = "selection_title") {
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f).then(titleRes?.let { Modifier.translationEditTarget(it) } ?: Modifier))
                            titleAction?.invoke()
                        }
                    }
                    content(width)
                }
            }
            footer?.invoke()
        }
    }
}

@Composable
internal fun NeslandSelectionSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    @StringRes placeholderRes: Int? = null,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text(placeholder, modifier = placeholderRes?.let { Modifier.translationEditTarget(it) } ?: Modifier) },
        leadingIcon = { Icon(painterResource(R.drawable.rounded_search_24), stringResource(R.string.action_search)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
internal fun <T : Any> NeslandChoiceSheet(
    title: String,
    options: List<SelectionOption<T>>,
    selected: Set<T>,
    style: SelectionStyle,
    onDismissRequest: () -> Unit,
    onChoose: (T) -> Unit,
    searchable: Boolean = options.size > 8,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    canDismiss: Boolean = true,
    @StringRes titleRes: Int? = null,
    leadingContent: (@Composable (T) -> Unit)? = null,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(options, query) {
        val normalized = normalizeSettingSearch(query)
        options.filter { normalizeSettingSearch(it.title + " " + it.description.orEmpty() + " " + it.value + " " + it.searchKeywords).contains(normalized) }
    }
    NeslandSelectionSheetFrame(title, onDismissRequest, fullHeight = searchable || options.size > 6, footer = footer, canDismiss = canDismiss, titleRes = titleRes) {
        if (header != null) item(key = "choice_header") {
            Column(Modifier.padding(bottom = 12.dp)) { header() }
        }
        if (searchable) item(key = "choice_search") {
            NeslandSelectionSearch(query, { query = it }, stringResource(R.string.label_search), Modifier.fillMaxWidth().padding(bottom = 16.dp), placeholderRes = R.string.label_search)
        }
        if (filtered.isEmpty()) item(key = "selection_empty") {
            TranslatableText(R.string.tasker_picker_no_results, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp))
        }
        filtered.groupBy { it.section }.forEach { (section, rows) ->
            selectionSectionRows(section, rows, key = { "choice:" + it.value }) { index, count, option, appearance ->
                val top = if (index == 0) 24.dp else 0.dp
                val bottom = if (index == count - 1) 24.dp else 0.dp
                NeslandSelectionRow(
                    title = option.title,
                    description = option.description,
                    titleRes = option.titleRes,
                    descriptionRes = option.descriptionRes,
                    selected = option.value in selected,
                    style = style,
                    enabled = option.enabled,
                    onClick = { onChoose(option.value) },
                    leading = {
                        if (leadingContent != null) leadingContent(option.value)
                        else NeslandSelectionIcon(option.iconRes ?: R.drawable.rounded_checklist_24)
                    },
                    modifier = appearance.padding(bottom = if (index == count - 1) 16.dp else 2.dp)
                        .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)),
                )
            }
        }
    }
}

/** Same confirmation footer for a staged selection; destructive choices are explicit. */
@Composable
internal fun NeslandSelectionConfirmFooter(
    confirmLabel: String,
    onConfirm: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onCancel: (() -> Unit)? = null,
    cancelEnabled: Boolean = true,
    @StringRes confirmLabelRes: Int? = null,
) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onCancel != null) HostActionTarget(R.string.action_cancel) { target ->
            TextButton(onClick = onCancel, enabled = cancelEnabled, modifier = target) {
                Text(stringResource(R.string.action_cancel))
            }
        }
        HostActionTarget(confirmLabelRes, modifier = Modifier.weight(1f)) { target ->
            NeslandDialogPrimaryButton(onClick = onConfirm, modifier = target, enabled = enabled, destructive = destructive) {
                Text(confirmLabel)
            }
        }
    }
}
