package pl.nes0x.nesland.ui.shell

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import com.sameerasw.essentials.domain.deeplink.DeepLinkTarget
import com.sameerasw.essentials.ui.modifiers.linkTarget
import com.sameerasw.essentials.domain.model.Feature
import com.sameerasw.essentials.domain.registry.FeatureRegistry
import com.sameerasw.essentials.ui.core.cards.FeatureCard
import com.sameerasw.essentials.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.essentials.ui.features.display.IslandSettingsSection
import com.sameerasw.essentials.utils.PermissionUIHelper
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.ui.design.NeslandRootContent
import pl.nes0x.nesland.R

@Composable
fun ToolsTabScreen(
    viewModel: MainViewModel,
    contentPadding: PaddingValues,
    onOpenFeature: (String) -> Unit,
) {
    val context = LocalContext.current
    var requestingPermissionsFor by remember { mutableStateOf<Pair<Int, List<String>>?>(null) }

    requestingPermissionsFor?.let { (titleRes, keys) ->
        PermissionsBottomSheet(
            onDismissRequest = {
                requestingPermissionsFor = null
                viewModel.check(context)
            },
            featureTitle = stringResource(titleRes),
            permissions = PermissionUIHelper.getPermissionItems(keys, context, viewModel),
        )
    }

    NeslandRootContent(contentPadding) {

        IslandSettingsSection(R.string.ux_tools_display_activities) {
            ToolFeatureCard(
                featureId = "Live updates",
                viewModel = viewModel,
                onOpenFeature = onOpenFeature,
                onRequestPermissions = { page ->
                    requestingPermissionsFor = page.title to page.permissionKeys
                },
            )
            ToolFeatureCard(
                featureId = "Caffeinate",
                viewModel = viewModel,
                onOpenFeature = onOpenFeature,
                onRequestPermissions = { page ->
                    requestingPermissionsFor = page.title to page.permissionKeys
                },
            )
        }
        IslandSettingsSection(R.string.ux_tools_buttons_apps) {
            ToolFeatureCard(
                featureId = "Button remap",
                viewModel = viewModel,
                onOpenFeature = onOpenFeature,
                onRequestPermissions = { page ->
                    requestingPermissionsFor = page.title to page.permissionKeys
                },
            )
            ToolFeatureCard(
                featureId = "Conscious gate",
                viewModel = viewModel,
                onOpenFeature = onOpenFeature,
                onRequestPermissions = { page ->
                    requestingPermissionsFor = page.title to page.permissionKeys
                },
            )
        }
        IslandSettingsSection(R.string.ux_tools_travel_navigation) {
            ToolFeatureCard(
                featureId = "Maps power saving mode",
                viewModel = viewModel,
                onOpenFeature = onOpenFeature,
                onRequestPermissions = { page ->
                    requestingPermissionsFor = page.title to page.permissionKeys
                },
            )
            ToolFeatureCard(
                featureId = "Location reached",
                viewModel = viewModel,
                onOpenFeature = onOpenFeature,
                onRequestPermissions = { page ->
                    requestingPermissionsFor = page.title to page.permissionKeys
                },
            )
        }
    }
}

@Composable
private fun ToolFeatureCard(
    featureId: String,
    viewModel: MainViewModel,
    onOpenFeature: (String) -> Unit,
    onRequestPermissions: (Feature) -> Unit,
) {
    val context = LocalContext.current
    val page = remember(featureId) { FeatureRegistry.ALL_FEATURES.first { it.id == featureId } }
    val requestOrToggle: (Boolean) -> Unit = { enabled ->
        val missing = PermissionUIHelper.getPermissionItems(page.permissionKeys, context, viewModel)
        if (missing.any { !it.isGranted }) {
            onRequestPermissions(page)
        } else {
            page.onToggle(viewModel, context, enabled)
        }
    }
    FeatureCard(
        whatsNewId = page.id,
        modifier = Modifier.linkTarget(DeepLinkTarget.Feature(page.id)),
        title = page.title,
        description = page.description,
        iconRes = page.iconRes,
        hasIconBackground = true,
        isEnabled = page.isEnabled(viewModel),
        isToggleEnabled = page.isToggleEnabled(viewModel, context),
        showToggle = page.showToggle,
        isBeta = page.isBeta,
        isUnsupported = !page.isDeviceSupported(context),
        onDisabledToggleClick = { requestOrToggle(true) },
        onToggle = requestOrToggle,
        onClick = {
            if (page.isDeviceSupported(context)) {
                onOpenFeature(page.id)
            }
        },
    )
}
