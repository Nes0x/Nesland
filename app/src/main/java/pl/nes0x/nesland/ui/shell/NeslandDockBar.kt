package pl.nes0x.nesland.ui.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.domain.registry.WhatsNewRegistry
import com.sameerasw.essentials.ui.state.WhatsNewState
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import com.sameerasw.essentials.ui.modifiers.linkTarget
import pl.nes0x.nesland.ui.design.NeslandTokens
import pl.nes0x.nesland.ui.design.LocalRootNavigationSwipe
import pl.nes0x.nesland.ui.design.navigationStepSwipe
import pl.nes0x.taskerislandintegration.design.NavigationDock
import pl.nes0x.taskerislandintegration.design.DockedNavigationRow

/**
 * Shared floating dock surface. It uses the same margins, top corners, elevation and
 * gesture inset for the shell dock and the builder dock, so one dock replaces the other.
 */
@Composable
fun NeslandDockSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    NavigationDock(modifier, content = content)
}

/** Row geometry shared by the shell dock and the builder dock. */
@Composable
fun NeslandDockRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    DockedNavigationRow(modifier, content)
}

/**
 * Docked floating navigation bar attached to the bottom edge with side margins,
 * rounded top corners and the gesture inset painted inside the bar.
 * The active tab expands to fit its full label; inactive tabs show icons only.
 */
@Composable
fun NeslandDockBar(
    selected: NeslandTab,
    onSelect: (NeslandTab) -> Unit,
    modifier: Modifier = Modifier,
    showTools: Boolean = false,
) {
    val tabs = NeslandTab.dockTabs(showTools)
    NeslandDockSurface(modifier) {
        NeslandDockRow(modifier = Modifier.navigationStepSwipe(LocalRootNavigationSwipe.current).selectableGroup()) {
            tabs.forEach { tab ->
                CopyLinkHost(
                    modifier = Modifier.weight(if (tab == selected) 1.7f else 1f).linkTarget(DeepLinkTarget.Shell(tab)),
                    title = tab.label,
                    menuAboveAnchor = true,
                ) {
                    DockItem(
                        tab = tab,
                        active = tab == selected,
                        onClick = { if (tab != selected) onSelect(tab) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockItem(
    tab: NeslandTab,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (active) colors.primary else colors.surfaceContainerHigh,
        animationSpec = tween(220),
        label = "dock_item_container",
    )
    val content by animateColorAsState(
        targetValue = if (active) colors.onPrimary else colors.onSurfaceVariant,
        animationSpec = tween(220),
        label = "dock_item_content",
    )
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(tab.label)
    val hasChanges = WhatsNewState.isNewFeature(WhatsNewRegistry.scope(tab))
    val changeLabel = stringResource(R.string.whats_new_marked)
    Box(
        modifier = modifier
            .height(NeslandTokens.DockItemHeight - 12.dp)
            .clip(NeslandTokens.pillShape())
            .background(container)
            .selectable(
                selected = active,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onClick()
                },
            )
            .then(if (hasChanges) Modifier.semantics { stateDescription = changeLabel } else Modifier)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = active,
            transitionSpec = { (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.9f)) togetherWith (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.9f)) },
            label = "dock_item_content_anim",
        ) { isActive ->
            if (isActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        painter = painterResource(tab.icon),
                        contentDescription = null,
                        tint = content,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = content,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                    )
                }
            } else {
                Icon(
                    painter = painterResource(tab.icon),
                    contentDescription = label,
                    tint = content,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (hasChanges) {
            Icon(
                painterResource(R.drawable.rounded_auto_awesome_24),
                contentDescription = null,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 3.dp).size(12.dp),
                tint = if (active) colors.onPrimary else colors.primary,
            )
        }
    }
}

