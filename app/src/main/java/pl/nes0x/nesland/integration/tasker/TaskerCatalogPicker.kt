package pl.nes0x.nesland.integration.tasker

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import pl.nes0x.taskerislandintegration.design.HostActionTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.registry.normalizeSettingSearch
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.design.NeslandSelectionSheetFrame
import pl.nes0x.nesland.ui.design.NeslandSelectionRow
import pl.nes0x.nesland.ui.design.NeslandSelectionIcon
import pl.nes0x.nesland.ui.design.NeslandSelectionSearch
import pl.nes0x.nesland.ui.design.SelectionStyle
import pl.nes0x.nesland.ui.shell.NeslandDockRow
import pl.nes0x.nesland.ui.shell.NeslandDockSurface

/** Display-only categories. Selection returns the unchanged native/Kit wire value. */
internal data class TaskerPickerItem(
    val id: String,
    val title: String,
    val summary: String? = null,
    @DrawableRes val iconRes: Int? = null,
    @StringRes val titleRes: Int? = null,
    @StringRes val summaryRes: Int? = null,
)
internal data class TaskerPickerCategory(
    val key: String,
    val title: String,
    val items: List<TaskerPickerItem>,
    val summary: String? = null,
    @DrawableRes val iconRes: Int = R.drawable.rounded_grid_view_24,
    @StringRes val sectionTitleRes: Int? = null,
    val children: List<TaskerPickerCategory> = emptyList(),
    @StringRes val titleRes: Int? = null,
    @StringRes val summaryRes: Int? = null,
) {
    val optionCount: Int get() = items.size + children.sumOf { it.optionCount }

    fun containsSelection(selected: String?): Boolean =
        items.any { it.id == selected } || children.any { it.containsSelection(selected) }

    fun directItem(): TaskerPickerItem? =
        if (children.isEmpty()) items.singleOrNull()?.takeIf { it.title == title } else null
}

internal data class TaskerPickerResult(val path: List<TaskerPickerCategory>, val item: TaskerPickerItem) {
    val category: TaskerPickerCategory get() = path.last()
    val sectionTitleRes: Int? get() = path.firstNotNullOfOrNull { it.sectionTitleRes }
    val breadcrumb: String get() = path.joinToString(" / ") { it.title }
}

internal fun taskerPickerPath(
    categories: List<TaskerPickerCategory>,
    keys: List<String>,
): List<TaskerPickerCategory> {
    val effectiveKeys = keys.ifEmpty { categories.singleOrNull()?.let { listOf(it.key) }.orEmpty() }
    return buildList {
        var siblings = categories
        for (key in effectiveKeys) {
            val node = siblings.firstOrNull { it.key == key } ?: break
            add(node)
            siblings = node.children
        }
    }
}

internal fun taskerPickerOptions(
    categories: List<TaskerPickerCategory>,
    parent: List<TaskerPickerCategory> = emptyList(),
): List<TaskerPickerResult> = categories.flatMap { category ->
    val path = parent + category
    category.items.map { TaskerPickerResult(path, it) } + taskerPickerOptions(category.children, path)
}

/** Keep the custom section first, while preserving the original order of each category. */
internal fun <T> taskerPickerSections(items: List<T>, section: (T) -> Int?): List<Pair<Int?, List<T>>> =
    items.groupBy(section).entries.sortedBy {
        when (it.key) {
            R.string.tasker_picker_custom_elements_section -> 0
            R.string.tasker_picker_builtin_elements_section -> 1
            else -> 2
        }
    }.map { it.key to it.value }

/** Global, accent-insensitive filtering uses the same text normalization as settings search. */
internal fun searchTaskerCatalog(
    categories: List<TaskerPickerCategory>,
    raw: String,
    sectionTitles: Map<Int, String> = emptyMap(),
): List<TaskerPickerResult> {
    val query = normalizeSettingSearch(raw)
    if (query.isBlank()) return emptyList()
    val words = query.split(Regex("\\s+")).filter(String::isNotBlank)
    return taskerPickerOptions(categories).filter { result ->
        val categoryText = result.path.flatMap { listOf(
            it.title, it.summary.orEmpty(), it.sectionTitleRes?.let(sectionTitles::get).orEmpty(),
        ) }
        val searchable = normalizeSettingSearch(
            (categoryText + listOf(result.item.title, result.item.summary.orEmpty())).joinToString(" "),
        )
        words.all { searchable.contains(it) }
    }
}
/**
 * A real, full-height category browser, not a 270-row popup. Searches always cover the entire
 * catalog, while category pages keep the initial screen small and discoverable.
 */
@Composable
internal fun TaskerCatalogPicker(
    title: String,
    categories: List<TaskerPickerCategory>,
    selected: String?,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
    @StringRes titleRes: Int? = null,
) {
    var keys by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var query by rememberSaveable { mutableStateOf("") }
    val path = taskerPickerPath(categories, keys)
    val category = path.lastOrNull()
    val canGoBack = path.size > (if (categories.size == 1) 1 else 0)
    val searching = query.isNotBlank()
    val sectionTitles = remember(categories) { taskerPickerOptions(categories).mapNotNull { it.sectionTitleRes }.distinct() }
        .associateWith { stringResource(it) }
    val results = remember(categories, query, sectionTitles) { searchTaskerCatalog(categories, query, sectionTitles) }
    val rootScroll = rememberLazyListState()
    val nodeScrolls = remember { mutableMapOf<List<String>, LazyListState>() }
    val searchScroll = rememberLazyListState()
    LaunchedEffect(query) { if (searching) searchScroll.scrollToItem(0) }

    fun back() {
        when {
            searching -> query = ""
            canGoBack -> keys = path.dropLast(1).map { it.key }
            else -> onClose()
        }
    }

    val scroll = when {
        searching -> searchScroll
        category == null -> rootScroll
        else -> nodeScrolls.getOrPut(path.map { it.key }) { LazyListState() }
    }
    val fontScale = LocalDensity.current.fontScale
    val childCategories = category?.children ?: categories
    NeslandSelectionSheetFrame(
        title = if (searching) title else category?.title ?: title,
        titleRes = if (searching) titleRes else category?.titleRes ?: titleRes,
        onDismissRequest = onClose,
        onBack = if (searching || canGoBack) ::back else null,
        fullHeight = true,
        listState = scroll,
        footer = {
            NeslandDockSurface {
                NeslandDockRow {
                    Button(onClick = ::back, modifier = Modifier.weight(1f)) {
                        Icon(painterResource(R.drawable.rounded_arrow_back_24), contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(
                            when {
                                searching -> stringResource(R.string.tasker_picker_clear_search)
                                canGoBack -> path.getOrNull(path.lastIndex - 1)?.title
                                    ?: stringResource(R.string.tasker_picker_categories)
                                else -> stringResource(R.string.action_cancel)
                            },
                            Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        },
    ) { width ->
        item(key = "catalog_search") {
            if (!searching && category == null) {
                TranslatableText(stringResId = R.string.tasker_picker_category_intro, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            NeslandSelectionSearch(query, { query = it }, stringResource(R.string.tasker_picker_search_all),
                Modifier.fillMaxWidth().padding(bottom = 16.dp, top = 8.dp))
        }
        val columns = taskerCategoryColumnCount(width.value, fontScale)
        if (searching) {
            if (results.isEmpty()) item {
                TranslatableText(stringResId = R.string.tasker_picker_no_results, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
            }
            taskerPickerSections(results) { it.sectionTitleRes }.forEachIndexed { sectionIndex, (sectionTitle, matches) ->
                if (sectionTitle != null) item(key = "catalog-search-section:$sectionTitle") {
                    TaskerPickerSectionHeading(sectionTitle, sectionIndex > 0)
                }
                itemsIndexed(matches, key = { _, result -> result.path.joinToString("/") { it.key } + ":" + result.item.id }) { index, result ->
                    val detail = listOfNotNull(result.breadcrumb, result.item.summary).joinToString(" | ")
                    TaskerPickerRow(result.item, result.category.iconRes, detail, selected == result.item.id, index, matches.size) { onSelect(result.item.id) }
                }
            }
        } else {
            category?.summary?.let { summary ->
                item(key = "catalog_summary") { Text(summary, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 16.dp)) }
            }
            taskerPickerSections(childCategories) { it.sectionTitleRes }.forEachIndexed { sectionIndex, (sectionTitle, sections) ->
                if (sectionTitle != null) item(key = "catalog-section:$sectionTitle") {
                    TaskerPickerSectionHeading(sectionTitle, sectionIndex > 0)
                }
                items(sections.chunked(columns), key = { "category:" + it.first().key }) { row ->
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = NeslandTokens.SectionContentSpacing),
                        horizontalArrangement = Arrangement.spacedBy(NeslandTokens.SectionContentSpacing),
                    ) {
                        row.forEach { section ->
                            val direct = section.directItem()
                            TaskerPickerCategoryCard(
                                category = section,
                                chosen = section.containsSelection(selected),
                                direct = direct != null,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            ) {
                                if (direct != null) onSelect(direct.id) else keys = path.map { it.key } + section.key
                            }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (category != null) {
                itemsIndexed(category.items, key = { _, entry -> "option:" + entry.id }) { index, entry ->
                    TaskerPickerRow(entry, category.iconRes, entry.summary, selected == entry.id, index, category.items.size) { onSelect(entry.id) }
                }
            }
        }
    }
}
@Composable
private fun TaskerPickerSectionHeading(@StringRes title: Int, separated: Boolean) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        if (separated) HorizontalDivider(Modifier.padding(bottom = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
        TranslatableText(stringResId = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TaskerPickerRow(
    item: TaskerPickerItem,
    @DrawableRes fallbackIcon: Int,
    summary: String?,
    chosen: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val top = if (index == 0) 24.dp else 0.dp
    val bottom = if (index == count - 1) 24.dp else 0.dp
    NeslandSelectionRow(
        title = item.title,
        description = summary,
        titleRes = item.titleRes,
        descriptionRes = item.summaryRes,
        selected = chosen,
        style = SelectionStyle.SINGLE,
        leading = { NeslandSelectionIcon(item.iconRes ?: fallbackIcon) },
        onClick = onClick,
        modifier = Modifier.padding(bottom = if (index == count - 1) 16.dp else 2.dp)
            .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)),
    )
}

// Keep two equal cards on ordinary phones; leave room for real, wrapped labels at large font sizes.
internal fun taskerCategoryColumnCount(availableWidthDp: Float, fontScale: Float): Int =
    if (availableWidthDp >= 2f * 132f * fontScale.coerceAtLeast(1f) + NeslandTokens.SectionContentSpacing.value) 2 else 1

@Composable
private fun TaskerPickerCategoryCard(
    category: TaskerPickerCategory,
    chosen: Boolean,
    direct: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    HostActionTarget(category.titleRes, modifier = modifier, descriptionRes = if (direct) category.summaryRes else R.string.tasker_picker_option_count) { target ->
        Surface(
            modifier = target.semantics { selected = chosen; role = Role.Button },
            color = if (chosen) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceBright,
            contentColor = if (chosen) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.large,
            onClick = onClick,
        ) {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 116.dp).padding(NeslandTokens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(NeslandTokens.SectionContentSpacing),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Icon(
                        painterResource(category.iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    if (chosen) Icon(
                        painterResource(R.drawable.rounded_check_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(category.title, style = MaterialTheme.typography.titleMedium)
                val summary = if (direct) category.summary else stringResource(R.string.tasker_picker_option_count, category.optionCount)
                if (!summary.isNullOrBlank()) {
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}