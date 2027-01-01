package pl.nes0x.nesland.ui.shell

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import com.sameerasw.essentials.ui.core.cards.FeatureCard
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.essentials.ui.features.display.ISLAND_BEHAVIOR_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_BRIEF_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_DURATION_FEATURE_ID
import com.sameerasw.essentials.ui.navigation.Destinations
import com.sameerasw.essentials.ui.features.display.ISLAND_ELEMENTS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_HAPTICS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_INTERACTIONS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_PLACEMENT_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.ISLAND_VISUALS_FEATURE_ID
import com.sameerasw.essentials.ui.features.display.IslandSettingsSection
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.linkTarget
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.ui.design.NeslandRootContent
import pl.nes0x.nesland.playground.IslandPlayground
import pl.nes0x.nesland.playground.PlaygroundReviewSheet
import com.sameerasw.essentials.services.tiles.ScreenOffAccessibilityService
import pl.nes0x.nesland.haptics.rememberIslandHapticCapabilities
import pl.nes0x.nesland.haptics.islandHapticUnavailableReason
import pl.nes0x.nesland.haptics.islandHapticRecoveryAction
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandTokens

@Composable
fun IslandTabScreen(
    viewModel: MainViewModel,
    contentPadding: PaddingValues,
    onOpenFeature: (String) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val playground by IslandPlayground.active.collectAsState()
    val revision by IslandPlayground.revision.collectAsState()
    var refreshReview by remember { mutableStateOf(0) }
    val review = remember(playground, revision, refreshReview) { if (playground) IslandPlayground.review(context) else null }
    // null = no sheet; false = apply while continuing the session; true = finish the session.
    var reviewExit by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(playground) { if (!playground) reviewExit = null }
    if (playground && review != null && reviewExit != null) {
        PlaygroundReviewSheet(review, exiting = reviewExit == true,
            onDismiss = { reviewExit = null },
            onApply = { selected ->
                val saved = IslandPlayground.applyChanges(context, review, selected)
                if (saved) {
                    if (reviewExit == true) IslandPlayground.stop()
                    reviewExit = null
                } else refreshReview++
                saved
            },
            onDiscard = { reviewExit = null; IslandPlayground.stop() },
        )
    }
    val connected by ScreenOffAccessibilityService.connectionState.collectAsState()
    var requestingPermissionsFor by remember { mutableStateOf<Pair<Int, List<String>>?>(null) }

    if (requestingPermissionsFor != null) {
        val (titleRes, permKeys) = requestingPermissionsFor!!
        val permissionItems = PermissionUIHelper.getPermissionItems(permKeys, context, viewModel)
        PermissionsBottomSheet(
            onDismissRequest = {
                requestingPermissionsFor = null
                viewModel.check(context)
            },
            featureTitle = stringResource(titleRes),
            permissions = permissionItems,
        )
    }

    NeslandRootContent(contentPadding) {
        RoundedCardContainer(spacing = 2.dp, cornerRadius = NeslandTokens.CardCorner) {
            IconToggleItem(
                iconRes = R.drawable.rounded_pill_24,
                pastelIcon = true,
                title = stringResource(R.string.island_enable_title),
                titleRes = R.string.island_enable_title,
                modifier = Modifier.highlight("island_enabled"),
                isChecked = viewModel.isIslandEnabled.value,
                enabled = !playground,
                onCheckedChange = { checked ->
                    HapticUtil.performVirtualKeyHaptic(view)
                    if (checked) {
                        if (!viewModel.isAccessibilityEnabled.value) {
                            requestingPermissionsFor =
                                Pair(R.string.island_title, listOf("ACCESSIBILITY", "NOTIFICATION_LISTENER"))
                        } else {
                            viewModel.setIslandEnabled(true)
                        }
                    } else {
                        viewModel.setIslandEnabled(false)
                    }
                },
            )
        }

        RoundedCardContainer(spacing = 2.dp, cornerRadius = NeslandTokens.CardCorner) {
            val playgroundDescription = when {
                playground -> R.string.playground_mode_active
                !viewModel.isIslandEnabled.value -> R.string.playground_mode_disabled
                !connected && viewModel.isAccessibilityEnabled.value -> R.string.health_service_disconnected
                !connected -> R.string.island_status_accessibility_missing
                else -> R.string.playground_mode_desc
            }
            IconToggleItem(
                iconRes = R.drawable.rounded_science_24,
                pastelIcon = true,
                title = stringResource(R.string.playground_mode_title),
                titleRes = R.string.playground_mode_title,
                description = stringResource(playgroundDescription),
                descriptionRes = playgroundDescription,
                isChecked = playground,
                enabled = playground || (viewModel.isIslandEnabled.value && connected),
                onCheckedChange = { enabled ->
                    if (enabled) IslandPlayground.start()
                    else if (IslandPlayground.review(context)?.hasEdits == true) {
                        refreshReview++
                        reviewExit = true
                    } else IslandPlayground.stop()
                },
                modifier = Modifier.whatsNewSetting(IslandPlayground.SETTING, "Island")
                    .highlight(IslandPlayground.SETTING),
            )
            if (playground && review?.hasEdits == true) {
                Button(onClick = { refreshReview++; reviewExit = false }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (review.changes.isEmpty()) stringResource(R.string.playground_review_title) else stringResource(R.string.playground_apply_count, review.changes.size))
                }
            }
        }

        pl.nes0x.nesland.diagnostics.IslandHealthRootCard(viewModel) {
            onOpenFeature(pl.nes0x.nesland.diagnostics.ISLAND_ISSUES_FEATURE_ID)
        }

        // Personalization: look, size and placement of the island.
        NeslandPageGroup(
            titleRes = R.string.ux_island_look_title,
            ids = arrayOf(ISLAND_PLACEMENT_FEATURE_ID, ISLAND_VISUALS_FEATURE_ID),
            onOpenFeature = onOpenFeature,
        )

        // Content and auxiliary surfaces.
        IslandSettingsSection(R.string.island_tab_section_elements) {
            NeslandFeatureRow(ISLAND_ELEMENTS_FEATURE_ID, onOpenFeature)
            NeslandFeatureRow(ISLAND_BRIEF_FEATURE_ID, onOpenFeature)
            IslandDirectSettingsRow(
                title = R.string.island_defaults_bubbles_title,
                description = R.string.island_defaults_bubbles_desc,
                icon = R.drawable.rounded_bubble_24,
                target = DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_bubbles"),
            )
        }

        // Default behavior is separate from individual exception rules.
        IslandSettingsSection(R.string.island_tab_section_behavior) {
            IslandDirectSettingsRow(
                title = R.string.island_defaults_visibility_title,
                description = R.string.island_defaults_visibility_desc,
                icon = R.drawable.rounded_visibility_24,
                target = DeepLinkTarget.Feature(ISLAND_BEHAVIOR_FEATURE_ID, "island_defaults_visibility"),
            )
            NeslandFeatureRow(ISLAND_DURATION_FEATURE_ID, onOpenFeature)
            NeslandFeatureRow(ISLAND_INTERACTIONS_FEATURE_ID, onOpenFeature)
            NeslandFeatureRow(ISLAND_HAPTICS_FEATURE_ID, onOpenFeature)
        }

        IslandSettingsSection(R.string.ux_island_rules_section) {
            NeslandFeatureRow(ISLAND_BEHAVIOR_FEATURE_ID, onOpenFeature)
        }
    }
}

@Composable
private fun NeslandPageGroup(
    titleRes: Int,
    ids: Array<String>,
    onOpenFeature: (String) -> Unit,
) {
    IslandSettingsSection(titleRes) {
        ids.forEach { id -> NeslandFeatureRow(id, onOpenFeature) }
    }
}

@Composable
private fun NeslandFeatureRow(id: String, onOpenFeature: (String) -> Unit) {
    val context = LocalContext.current
    val page = remember(id) { FeatureRegistry.ALL_FEATURES.first { it.id == id } }
    val capabilities = if (id == ISLAND_HAPTICS_FEATURE_ID) rememberIslandHapticCapabilities() else null
    val unavailableReason = if (capabilities != null) {
        islandHapticUnavailableReason(capabilities)?.let { stringResource(it) }
    } else Destinations.unavailableFeatureReason(context, id)
    FeatureCard(
        title = page.title,
        unavailableReason = unavailableReason,
        onUnavailableOpenSettings = capabilities?.let { islandHapticRecoveryAction(context, it) },
        whatsNewId = page.id,
        modifier = Modifier.linkTarget(DeepLinkTarget.Feature(page.id)),
        description = page.description,
        iconRes = page.iconRes,
        hasIconBackground = true,
        isEnabled = true,
        showToggle = false,
        onToggle = {},
        onClick = { onOpenFeature(id) },
    )
}

@Composable
private fun IslandDirectSettingsRow(title: Int, description: Int, icon: Int, target: DeepLinkTarget.Feature) {
    val context = LocalContext.current
    FeatureCard(
        title = title,
        description = description,
        iconRes = icon,
        hasIconBackground = true,
        modifier = Modifier.linkTarget(target).then(
            target.settingKey?.let { Modifier.whatsNewSetting(it, target.featureId) } ?: Modifier,
        ),
        isEnabled = true,
        showToggle = false,
        onToggle = {},
        onClick = { Destinations.openFeature(context, target.featureId, target.settingKey) },
    )
}
