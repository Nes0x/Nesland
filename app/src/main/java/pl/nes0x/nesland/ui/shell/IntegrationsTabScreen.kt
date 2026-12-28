package pl.nes0x.nesland.ui.shell

import pl.nes0x.nesland.integration.api.IslandApiAccess
import pl.nes0x.nesland.integration.api.IslandEventContract

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import pl.nes0x.nesland.ui.design.NeslandDisclosure
import pl.nes0x.nesland.ui.design.NeslandDisclosureChevron
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.core.cards.SettingsIconBadge
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.utils.HapticUtil
import com.sameerasw.essentials.ui.modifiers.LocalHighlightSetting
import pl.nes0x.taskerislandintegration.design.HostActionTarget
import com.sameerasw.essentials.ui.modifiers.highlight
import com.sameerasw.essentials.ui.modifiers.whatsNewSetting
import pl.nes0x.nesland.ui.design.NeslandSectionGroup
import pl.nes0x.nesland.ui.design.NeslandRootContent
import pl.nes0x.nesland.R
import pl.nes0x.nesland.integration.automation.AutomationTemplates
import pl.nes0x.nesland.integration.host.NeslandInProcessHostAdapter
import pl.nes0x.nesland.integration.tasker.AppAutomationAccess
import pl.nes0x.nesland.integration.tasker.PluginHosts
import androidx.lifecycle.compose.LifecycleResumeEffect
import pl.nes0x.nesland.ui.design.NeslandSectionHeader
import pl.nes0x.nesland.ui.design.NeslandTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntegrationsTabScreen(
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var revision by remember { mutableIntStateOf(0) }
    val allowOpen = remember(revision) { IslandApiAccess.allowOpen(context) }
    val appAutomationEnabled = remember(revision) { AppAutomationAccess.isEnabled(context) }
    LifecycleResumeEffect(Unit) {
        revision++
        onPauseOrDispose {}
    }
    val templates = AutomationTemplates.all
    val installedHosts = remember(revision) { PluginHosts.installedHosts(context).map { it.packageName }.toSet() }
    val externalSettings = remember { SettingsRepository(context) }
    var externalToken by remember(revision) { mutableStateOf(externalSettings.getExternalControlToken().orEmpty()) }
    var isExternalTokenVisible by remember(revision) { mutableStateOf(false) }
    var guideExpanded by rememberSaveable { mutableStateOf(false) }
    val highlightSetting = LocalHighlightSetting.current
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(highlightSetting) {
        when (highlightSetting) {
            "integrations_guide" -> guideExpanded = true
            "integrations_advanced", "integrations_external", "integrations_allow_open" -> advancedExpanded = true
            else -> Unit
        }
    }

    fun copy(text: String) {
        runCatching {
            context.getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
        }
    }

    NeslandRootContent(contentPadding) {
        NeslandSectionGroup {
            NeslandSectionHeader(stringResource(R.string.automation_plugin_hosts_title), modifier = Modifier.highlight("integrations_hosts"), titleRes = R.string.automation_plugin_hosts_title)
            RoundedCardContainer(modifier = Modifier.whatsNewSetting("integrations_hosts")) {
                PluginHosts.hosts.sortedByDescending { it.packageName in installedHosts }.forEach { host ->
                    val installed = host.packageName in installedHosts
                    val capabilityRes = when (host.packageName) {
                        PluginHosts.TASKER -> R.string.automation_host_tasker_support
                        PluginHosts.MACRODROID -> R.string.automation_host_macrodroid_support
                        PluginHosts.AUTOMATE -> R.string.automation_host_automate_support
                        else -> return@forEach
                    }
                    val iconRes = when (host.packageName) {
                        PluginHosts.TASKER -> R.drawable.rounded_bolt_24
                        PluginHosts.MACRODROID -> R.drawable.rounded_smart_toy_24
                        PluginHosts.AUTOMATE -> R.drawable.rounded_hub_24
                        else -> R.drawable.rounded_extension_24
                    }
                    val statusRes = if (installed) R.string.automation_plugin_status_installed else R.string.automation_plugin_status_missing
                    HostActionTarget(statusRes, descriptionRes = capabilityRes, modifier = Modifier.fillMaxWidth()) { target ->
                    Row(
                        modifier = target.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceBright)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SettingsIconBadge(iconRes = iconRes, colorKey = host.packageName, pastel = true)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(host.label, style = MaterialTheme.typography.bodyMedium)
                                Surface(
                                    shape = NeslandTokens.pillShape(),
                                    color = if (installed) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Text(
                                        stringResource(
                                            if (installed) R.string.automation_plugin_status_installed else R.string.automation_plugin_status_missing,
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (installed) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                stringResource(capabilityRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    }
                }
            }
        }

        RoundedCardContainer {
            IconToggleItem(
                pastelIcon = true,
                iconRes = R.drawable.rounded_settings_24,
                title = stringResource(R.string.app_tasker_access_title),
                titleRes = R.string.app_tasker_access_title,
                descriptionRes = R.string.app_tasker_access_summary,
                description = stringResource(R.string.app_tasker_access_summary),
                helpText = stringResource(R.string.app_tasker_access_revoke_summary),
                helpTextRes = R.string.app_tasker_access_revoke_summary,
                modifier = Modifier.whatsNewSetting("integrations_app_automation").highlight("integrations_app_automation"),
                isChecked = appAutomationEnabled,
                onCheckedChange = { enabled ->
                    runCatching { AppAutomationAccess.setEnabled(context, enabled) }
                        .onFailure { Toast.makeText(context, R.string.app_automation_access_change_failed, Toast.LENGTH_SHORT).show() }
                    revision++
                },
            )
        }

        RoundedCardContainer(
            spacing = 0.dp,
            containerColor = MaterialTheme.colorScheme.surfaceBright,
        ) {
            Column(Modifier.fillMaxWidth()) {
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_book_2_24,
                    title = stringResource(R.string.automation_plugin_templates),
                    titleRes = R.string.automation_plugin_templates,
                descriptionRes = R.string.ux_integrations_guide_desc,
                    description = stringResource(R.string.ux_integrations_guide_desc),
                    modifier = Modifier.highlight("integrations_guide"),
                    showToggle = false,
                    onClick = { guideExpanded = !guideExpanded },
                    trailingContent = {
                        NeslandDisclosureChevron(
                            expanded = guideExpanded,
                            contentDescription = stringResource(if (guideExpanded) R.string.action_collapse else R.string.action_expand),
                            size = 20.dp,
                        )
                    },
                )
                NeslandDisclosure(expanded = guideExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        templates.forEach { template ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val title = stringResource(template.titleRes)
                                val summary = stringResource(template.summaryRes)
                                val steps = template.stepResources.map { stringResource(it) }
                                HostActionTarget(template.titleRes, modifier = Modifier.fillMaxWidth()) { target ->
                                    Text(
                                        title,
                                        modifier = target.fillMaxWidth(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                HostActionTarget(template.summaryRes, modifier = Modifier.fillMaxWidth()) { target ->
                                    Text(
                                        summary,
                                        modifier = target.fillMaxWidth(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                template.stepResources.forEachIndexed { index, stepRes ->
                                    AutomationGuideStep(index + 1, stepRes)
                                }
                                HostActionTarget(R.string.automation_plugin_copy_template, modifier = Modifier.fillMaxWidth()) { target ->
                                    FilledTonalButton(
                                        modifier = target.fillMaxWidth(),
                                        onClick = {
                                            copy(
                                                buildString {
                                                    appendLine(title)
                                                    appendLine(summary)
                                                    steps.forEachIndexed { index, step -> appendLine("${index + 1}. $step") }
                                                },
                                            )
                                        },
                                    ) {
                                        Icon(painterResource(R.drawable.rounded_content_copy_24), contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(stringResource(R.string.automation_plugin_copy_template), modifier = Modifier.padding(start = 8.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        RoundedCardContainer(
            spacing = 0.dp,
            containerColor = MaterialTheme.colorScheme.surfaceBright,
        ) {
            Column(Modifier.fillMaxWidth()) {
                IconToggleItem(
                    pastelIcon = true,
                    iconRes = R.drawable.rounded_extension_24,
                    title = stringResource(R.string.ns_settings_advanced),
                    titleRes = R.string.ns_settings_advanced,
                    descriptionRes = R.string.ux_integrations_advanced_desc,
                    description = stringResource(R.string.ux_integrations_advanced_desc),
                    modifier = Modifier.highlight("integrations_advanced"),
                    showToggle = false,
                    onClick = { advancedExpanded = !advancedExpanded },
                    trailingContent = {
                        NeslandDisclosureChevron(
                            expanded = advancedExpanded,
                            contentDescription = stringResource(if (advancedExpanded) R.string.action_collapse else R.string.action_expand),
                            size = 20.dp,
                        )
                    },
                )
                NeslandDisclosure(expanded = advancedExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RoundedCardContainer {
                            IconToggleItem(
                                iconRes = R.drawable.rounded_open_in_new_24,
                                title = stringResource(R.string.automation_plugin_allow_open),
                                titleRes = R.string.automation_plugin_allow_open,
                                descriptionRes = R.string.automation_plugin_allow_open_desc,
                                modifier = Modifier.highlight("integrations_allow_open"),
                                description = stringResource(R.string.automation_plugin_allow_open_desc),
                                isChecked = allowOpen,
                                onCheckedChange = {
                                    IslandApiAccess.setAllowOpen(context, it)
                                    runCatching { NeslandInProcessHostAdapter.publish(context) }
                                    revision++
                                },
                            )
                        }

                        BroadcastDetails(onCopy = ::copy)

                        NeslandSectionHeader(stringResource(R.string.integrations_external_title), modifier = Modifier.highlight("integrations_external"), titleRes = R.string.integrations_external_title)
                        RoundedCardContainer {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HostActionTarget(R.string.integrations_external_desc, modifier = Modifier.fillMaxWidth()) { target ->
                                    Text(
                                        stringResource(R.string.integrations_external_desc),
                                        modifier = target.fillMaxWidth(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedTextField(
                                    value = externalToken,
                                    onValueChange = { externalToken = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = {
                                        HostActionTarget(R.string.ns_settings_external_token) { target ->
                                            Text(stringResource(R.string.ns_settings_external_token), modifier = target)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    visualTransformation = if (isExternalTokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        val visibilityRes = if (isExternalTokenVisible) R.string.content_desc_hide_token else R.string.content_desc_show_token
                                        HostActionTarget(visibilityRes) { target ->
                                            IconButton(onClick = { isExternalTokenVisible = !isExternalTokenVisible }, modifier = target) {
                                                Icon(
                                                    painterResource(if (isExternalTokenVisible) R.drawable.rounded_visibility_24 else R.drawable.rounded_visibility_off_24),
                                                    contentDescription = stringResource(visibilityRes),
                                                )
                                            }
                                        }
                                    },
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HostActionTarget(R.string.ns_action_generate, modifier = Modifier.weight(1f)) { target ->
                                        OutlinedButton(
                                            onClick = {
                                                externalToken = java.util.UUID.randomUUID().toString().replace("-", "")
                                                isExternalTokenVisible = true
                                            },
                                            modifier = target.fillMaxWidth(),
                                        ) {
                                            Text(stringResource(R.string.ns_action_generate))
                                        }
                                    }
                                    HostActionTarget(R.string.action_save, modifier = Modifier.weight(1f)) { target ->
                                        Button(
                                            onClick = {
                                                externalSettings.setExternalControlToken(externalToken)
                                                HapticUtil.performUIHaptic(view)
                                                Toast.makeText(context, R.string.external_control_token_saved, Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = target.fillMaxWidth(),
                                        ) {
                                            Text(stringResource(R.string.action_save))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AutomationGuideStep(number: Int, @StringRes stepRes: Int) {
    HostActionTarget(stepRes, modifier = Modifier.fillMaxWidth()) { target ->
        Surface(
            modifier = target.fillMaxWidth(),
            shape = RoundedCornerShape(NeslandTokens.CardCorner),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        Text(number.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
                Text(stringResource(stepRes), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
internal fun BroadcastDetails(onCopy: (String) -> Unit) {
    val eventName = IslandEventContract.ACTION
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HostActionTarget(R.string.guide_broadcast, modifier = Modifier.fillMaxWidth()) { target ->
            Text(
                stringResource(R.string.guide_broadcast, IslandEventContract.fields.joinToString(", ")),
                modifier = target.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Text(
                text = eventName,
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
        }
        HostActionTarget(R.string.automation_plugin_copy_event_name, modifier = Modifier.fillMaxWidth()) { target ->
            OutlinedButton(
                onClick = { onCopy(eventName) },
                modifier = target.fillMaxWidth(),
            ) {
                Icon(painterResource(R.drawable.rounded_content_copy_24), contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.automation_plugin_copy_event_name), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
