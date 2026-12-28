/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Modifiers
 * File: LinkKeyModifier.kt
 * Description: Tags a row with its deep link key so shared components can offer "Copy link".
 */

package com.sameerasw.essentials.ui.modifiers
import pl.nes0x.taskerislandintegration.design.contextMenuFocus
import pl.nes0x.taskerislandintegration.design.labelLongPress

import pl.nes0x.islandkit.cards.ui.R as KitR
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.domain.registry.AppSettingsRegistry
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import com.sameerasw.essentials.translation.TranslatableText
import pl.nes0x.taskerislandintegration.translation.TranslationStore
import pl.nes0x.taskerislandintegration.translation.TranslationEditorRequests
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenuItem
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.utils.HapticUtil

private data class LinkKeyElement(
    val key: String,
    val featureId: String?,
) : ModifierNodeElement<LinkKeyNode>() {
    override fun create() = LinkKeyNode()

    override fun update(node: LinkKeyNode) {}
}

private class LinkKeyNode : Modifier.Node()

private data class LinkTargetElement(
    val target: DeepLinkTarget,
) : ModifierNodeElement<LinkTargetNode>() {
    override fun create() = LinkTargetNode()

    override fun update(node: LinkTargetNode) {}
}

private class LinkTargetNode : Modifier.Node()

fun Modifier.linkTarget(target: DeepLinkTarget): Modifier = this.then(LinkTargetElement(target))

fun Modifier.linkKey(
    key: String,
    featureId: String? = null,
): Modifier = this.then(LinkKeyElement(key, featureId))

/** Page fallback for rows without a stable individual setting key. Never encodes their displayed values. */
val LocalCopyLinkPage = staticCompositionLocalOf<DeepLinkTarget?> { null }

private fun Modifier.hasExplicitLink(): Boolean =
    foldIn(false) { found, element -> found || element is LinkKeyElement || element is LinkTargetElement }

/** Resolve known setting labels to the existing search/deep-link registry. Explicit keys always win. */
@Composable
fun rememberLinkableModifier(modifier: Modifier, title: Any? = null, featureCard: Boolean = false): Modifier {
    if (modifier.hasExplicitLink() || title == null) return modifier
    val scope = LocalWhatsNewScope.current
    val page = LocalCopyLinkPage.current
    val highlight = LocalHighlightSetting.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val (target, inferredSettingKey) = remember(title, scope, page, featureCard, context, configuration) {
        fun matches(res: Int): Boolean = when (title) {
            is Int -> title == res
            is String -> runCatching { TranslationStore.get(context).resolve(context, res) == title }.getOrDefault(false)
            else -> false
        }
        val feature = if (featureCard) FeatureRegistry.ALL_FEATURES.filter { matches(it.title) }.singleOrNull() else null
        if (feature != null) DeepLinkTarget.Feature(feature.id) to null
        else {
            val key = when (scope) {
                AppSettingsRegistry.FEATURE_KEY -> AppSettingsRegistry.ALL.filter { matches(it.title) }.map { it.key }.distinct().singleOrNull()
                null -> null
                else -> FeatureRegistry.ALL_FEATURES.firstOrNull { it.id == scope }?.searchableSettings
                    ?.filter { matches(it.title) }?.map { it.targetSettingHighlightKey }?.distinct()?.singleOrNull()
            }
            when {
                key != null && scope == AppSettingsRegistry.FEATURE_KEY -> DeepLinkTarget.Settings(key) to key
                key != null && page is DeepLinkTarget.Shell -> page.copy(settingKey = key) to key
                key != null && scope != null -> DeepLinkTarget.Feature(scope, key) to key
                page != null -> page to null
                scope == AppSettingsRegistry.FEATURE_KEY -> DeepLinkTarget.Settings() to null
                scope != null -> DeepLinkTarget.Feature(scope) to null
                else -> null to null
            }
        }
    }
    // Only a positively resolved setting label may auto-highlight. Page fallback
    // links are for copying a destination, never for selecting a setting row.
    return if (target == null) modifier else modifier.linkTarget(target).highlight(inferredSettingKey != null && inferredSettingKey == highlight)
}

internal data class RowTranslationTarget(val id: Int, val description: Boolean)

/** A typed resource or an unambiguous registered setting is required; never match arbitrary user content globally. */
@Composable
internal fun rowTranslationTargets(modifier: Modifier, title: Any? = null, description: Any? = null): List<RowTranslationTarget> {
    val context = LocalContext.current
    val store = TranslationStore.get(context)
    if (!store.editing || !TranslationEditorRequests.canOpen(context)) return emptyList()
    val link = modifier.foldIn<LinkKeyElement?>(null) { found, element -> found ?: element as? LinkKeyElement }
    val target = modifier.foldIn<LinkTargetElement?>(null) { found, element -> found ?: element as? LinkTargetElement }?.target
    val scope = link?.featureId ?: LocalWhatsNewScope.current
    val settingKey = link?.key ?: when (target) {
        is DeepLinkTarget.Settings -> target.key
        is DeepLinkTarget.Feature -> target.settingKey
        is DeepLinkTarget.Shell -> target.settingKey
        else -> null
    }
    val featureId = (target as? DeepLinkTarget.Feature)?.featureId ?: scope
    val appSetting = if (settingKey != null && (scope == AppSettingsRegistry.FEATURE_KEY || target is DeepLinkTarget.Settings ||
            target is DeepLinkTarget.Shell && target.tab == pl.nes0x.nesland.ui.shell.NeslandTab.SETTINGS)) {
        AppSettingsRegistry.ALL.singleOrNull { it.key == settingKey }
    } else null
    val feature = FeatureRegistry.ALL_FEATURES.firstOrNull { it.id == featureId }
    val featureSetting = if (settingKey != null) feature?.searchableSettings?.singleOrNull { it.targetSettingHighlightKey == settingKey } else null
    val registeredTitle = appSetting?.title ?: featureSetting?.title ?: feature?.title?.takeIf { settingKey == null }
    val registeredDescription = appSetting?.description ?: featureSetting?.description ?: feature?.description?.takeIf { settingKey == null }
    fun exact(value: Any?, resource: Int?): Int? = when (value) {
        is Int -> value
        is String -> resource?.takeIf { runCatching { store.resolve(context, it) == value }.getOrDefault(false) }
        else -> null
    }?.takeIf { it != 0 && store.resourceKey(context, it) != null }
    return listOfNotNull(
        exact(title, registeredTitle)?.let { RowTranslationTarget(it, false) },
        exact(description, registeredDescription)?.let { RowTranslationTarget(it, true) },
    ).distinctBy { it.id }
}

@Composable
internal fun TranslationRowMenuItems(targets: List<RowTranslationTarget>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    targets.forEach { target ->
        SegmentedDropdownMenuItem(
            labelRes = if (target.description) KitR.string.translation_row_edit_description else KitR.string.translation_row_edit_title,
            leadingIcon = {
                Icon(painterResource(if (target.description) KitR.drawable.rounded_edit_24 else KitR.drawable.rounded_translate_24), null)
            },
            onClick = { onDismiss(); TranslationEditorRequests.open(context, target.id) },
        )
    }
}

// Returns a copy action when the modifier was tagged via linkKey/highlight inside a linkable screen
@Composable
fun rememberCopyLinkAction(modifier: Modifier): (() -> Unit)? {
    val target = remember(modifier) { modifier.foldIn<LinkTargetElement?>(null) { found, el -> found ?: el as? LinkTargetElement }?.target }
    val element = remember(modifier) { modifier.foldIn<LinkKeyElement?>(null) { found, el -> found ?: el as? LinkKeyElement } }
    val featureId = element?.featureId ?: LocalWhatsNewScope.current
    val page = LocalCopyLinkPage.current
    val context = LocalContext.current
    return remember<(() -> Unit)?>(target, element, featureId, page, context) {
        when {
            target != null -> {
                { Destinations.copyLink(context, target) }
            }
            element != null && element.featureId == null && page is DeepLinkTarget.Shell -> {
                { Destinations.copyLink(context, page.copy(settingKey = element.key)) }
            }
            element != null && featureId != null -> {
                { Destinations.copyLink(context, featureId, element.key) }
            }
            else -> null
        }
    }
}

@Composable
fun CopyLinkHost(
    modifier: Modifier = Modifier,
    title: Any? = null,
    menuAboveAnchor: Boolean = false,
    description: Any? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val linked = rememberLinkableModifier(modifier, title)
    val copyLinkAction = rememberCopyLinkAction(linked)
    val translationTargets = rowTranslationTargets(linked, title, description)
    val view = LocalView.current
    var showMenu by remember { mutableStateOf(false) }
    Box(
        propagateMinConstraints = true,
        modifier =
            if (copyLinkAction != null || translationTargets.isNotEmpty()) {
                linked.contextMenuFocus(showMenu).labelLongPress(translationTargets.firstOrNull()?.id ?: 0) {
                    HapticUtil.performVirtualKeyHaptic(view)
                    showMenu = true
                }
            } else {
                linked.contextMenuFocus(false)
            },
    ) {
        content()
        if (copyLinkAction != null || translationTargets.isNotEmpty()) {
            val copy: () -> Unit = {
                showMenu = false
                copyLinkAction?.invoke()
            }
            if (menuAboveAnchor) {
                if (showMenu) DockCopyLinkPopup(onDismiss = { showMenu = false }) {
                    if (copyLinkAction != null) CopyLinkMenuItem(copy)
                    TranslationRowMenuItems(translationTargets) { showMenu = false }
                }
            } else {
                SegmentedDropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    if (copyLinkAction != null) CopyLinkMenuItem(copy)
                    TranslationRowMenuItems(translationTargets) { showMenu = false }
                }
            }
        }
    }
}

/** Dock menus are centered above the pressed tab instead of using the default screen-edge offset. */
internal fun dockLinkPopupPosition(anchor: IntRect, window: IntSize, popup: IntSize, gap: Int): IntOffset {
    val maxX = (window.width - popup.width).coerceAtLeast(0)
    val margin = gap.coerceAtMost(maxX / 2)
    val x = (anchor.left + (anchor.width - popup.width) / 2).coerceIn(margin, maxX - margin)
    val maxY = (window.height - popup.height).coerceAtLeast(0)
    val y = (anchor.top - gap - popup.height).coerceIn(0, maxY)
    return IntOffset(x, y)
}

@Composable
private fun DockCopyLinkPopup(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val gap = with(LocalDensity.current) { 8.dp.roundToPx() }
    val position = remember(gap) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset = dockLinkPopupPosition(anchorBounds, windowSize, popupContentSize, gap)
        }
    }
    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            modifier = Modifier.width(IntrinsicSize.Max),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 4.dp,
        ) { androidx.compose.foundation.layout.Column { content() } }
    }
}

@Composable
fun CopyLinkMenuItem(onClick: () -> Unit) {
    SegmentedDropdownMenuItem(
        labelRes = R.string.action_copy_link,
        onClick = onClick,
        leadingIcon = {
            Icon(
                painter = painterResource(id = R.drawable.rounded_link_24),
                contentDescription = null,
            )
        },
    )
}
