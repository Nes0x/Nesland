package pl.nes0x.nesland.ui.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.components.menus.SegmentedDropdownMenu
import com.sameerasw.essentials.ui.modifiers.CopyLinkMenuItem
import com.sameerasw.essentials.ui.modifiers.rowTranslationTargets
import com.sameerasw.essentials.ui.modifiers.TranslationRowMenuItems
import pl.nes0x.taskerislandintegration.design.contextMenuFocus
import com.sameerasw.essentials.utils.HapticUtil
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandTokens

/** Same surface, dimensions and system insets as the main Dock; page actions replace tabs. */
@Composable
fun NeslandDetailDock(
    title: String,
    onBack: () -> Unit,
    onCopyLink: (() -> Unit)?,
    modifier: Modifier = Modifier,
    collapsed: Boolean = false,
    isBeta: Boolean = false,
    titleRes: Int? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val view = LocalView.current
    var showLinkMenu by remember(titleRes, title) { mutableStateOf(false) }
    val translationTargets = rowTranslationTargets(Modifier, titleRes)
    val displayTitle = titleRes?.let { stringResource(it) } ?: title
    NeslandDockSurface(modifier) {
        NeslandDockRow {
            BoxWithConstraints(Modifier.weight(1f)) {
                val width by animateDpAsState(if (collapsed) (NeslandTokens.DockItemHeight - 12.dp).coerceAtMost(maxWidth) else maxWidth, tween(240), label = "detail_dock_width")
            Surface(
                modifier = Modifier.contextMenuFocus(showLinkMenu).width(width).height(NeslandTokens.DockItemHeight - 12.dp),
                shape = NeslandTokens.pillShape(),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Row(
                    Modifier.fillMaxSize().combinedClickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.content_desc_back),
                        onClick = { HapticUtil.performVirtualKeyHaptic(view); onBack() },
                        onLongClick = if (onCopyLink != null || translationTargets.isNotEmpty()) { { HapticUtil.performVirtualKeyHaptic(view); showLinkMenu = true } } else null,
                    ).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(R.drawable.rounded_arrow_back_24),
                        contentDescription = stringResource(R.string.content_desc_back),
                        modifier = Modifier.size(24.dp),
                    )
                    AnimatedVisibility(
                        visible = !collapsed,
                        enter = fadeIn(tween(160)) + expandHorizontally(tween(240), expandFrom = Alignment.Start),
                        exit = fadeOut(tween(140)) + shrinkHorizontally(tween(240), shrinkTowards = Alignment.Start),
                        modifier = Modifier.weight(1f),
                    ) {
                        AnimatedContent(
                            targetState = displayTitle,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "detail_dock_title",
                        ) { label ->
                            Text(label, modifier = Modifier.padding(start = 12.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    AnimatedVisibility(visible = isBeta && !collapsed, enter = fadeIn(), exit = fadeOut()) {
                        Icon(painterResource(R.drawable.rounded_experiment_24), contentDescription = stringResource(R.string.label_beta), modifier = Modifier.size(18.dp))
                    }
                }
                if (onCopyLink != null || translationTargets.isNotEmpty()) {
                    SegmentedDropdownMenu(expanded = showLinkMenu, onDismissRequest = { showLinkMenu = false }) {
                        if (onCopyLink != null) CopyLinkMenuItem { showLinkMenu = false; onCopyLink() }
                        TranslationRowMenuItems(translationTargets) { showLinkMenu = false }
                    }
                }
            }
            }
            action?.invoke()
        }
    }
}

@Composable
fun NeslandDetailDockAction(icon: Int, @androidx.annotation.StringRes descriptionRes: Int, onClick: () -> Unit) {
    val view = LocalView.current
    val description = stringResource(descriptionRes)
    pl.nes0x.taskerislandintegration.design.HostActionTarget(descriptionRes) { target ->
        FloatingActionButton(
            modifier = target,
            onClick = { HapticUtil.performVirtualKeyHaptic(view); onClick() },
            containerColor = com.sameerasw.essentials.ui.theme.fabContainerColor(),
            contentColor = com.sameerasw.essentials.ui.theme.fabContentColor(),
            shape = MaterialTheme.shapes.large,
            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        ) {
            AnimatedContent(targetState = icon, transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) }, label = "detail_dock_action") { resource ->
                Icon(painterResource(resource), description)
            }
        }
    }
}

/** Bottom scroll clearance without cutting the scroll viewport off above the floating Dock. */
val LocalNeslandDockContentInset = staticCompositionLocalOf { 0.dp }

/** Standalone detail routes share the same overlay placement as the main navigation host. */
@Composable
fun NeslandFloatingPage(
    reserveDockSpace: Boolean = false,
    dock: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            val bottomInset = WindowInsets.navigationBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)
                .asPaddingValues().calculateBottomPadding()
            val clearance = NeslandTokens.DockItemHeight + bottomInset + 16.dp
            Box(Modifier.fillMaxSize().padding(bottom = if (reserveDockSpace) clearance else 0.dp)) {
                CompositionLocalProvider(LocalNeslandDockContentInset provides if (reserveDockSpace) 0.dp else clearance) {
                    content()
                }
            }
        }
        if (dock != null) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) { dock() }
    }
}
