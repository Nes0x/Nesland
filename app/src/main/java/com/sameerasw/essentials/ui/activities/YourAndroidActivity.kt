/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: Application Activities
 * File: YourAndroidActivity.kt
 * Description: Device overview and app list backup screen.
 */

package com.sameerasw.essentials.ui.activities

import com.sameerasw.essentials.translation.TranslatableText
import com.sameerasw.essentials.ui.navigation.AppRoutes
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.Color
import com.sameerasw.essentials.utils.DeviceImageMapper
import com.sameerasw.essentials.ui.components.rememberPullTitleHeaderState
import com.sameerasw.essentials.ui.components.PullTitleHeader
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.GsonBuilder
import pl.nes0x.nesland.R
import com.sameerasw.essentials.domain.DIYTabs
import com.sameerasw.essentials.domain.model.AppBackupItem
import com.sameerasw.essentials.domain.model.AppListBackup
import com.sameerasw.essentials.domain.model.DeviceBackupInfo
import com.sameerasw.essentials.ui.components.DeviceHeroCard
import com.sameerasw.essentials.ui.modifiers.edgeScrim
import com.sameerasw.essentials.ui.theme.EssentialsTheme
import com.sameerasw.essentials.utils.DeviceInfo
import com.sameerasw.essentials.utils.HapticUtil
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class YourAndroidViewModel : ViewModel() {
    var hasRunStartupAnimation = false
    val isExportingAppList = mutableStateOf(false)

    fun exportAppList(
        context: Context,
        uri: Uri,
    ) {
        viewModelScope.launch {
            isExportingAppList.value = true
            val success =
                withContext(Dispatchers.IO) {
                    try {
                        val pm = context.packageManager
                        val installedPackages = pm.getInstalledPackages(PackageManager.GET_META_DATA)
                        val downloadedApps =
                            installedPackages.filter { pkgInfo ->
                                val appInfo = pkgInfo.applicationInfo
                                if (appInfo != null) {
                                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                                    val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                                    !isSystem || isUpdatedSystem
                                } else {
                                    false
                                }
                            }

                        val backupApps =
                            downloadedApps.map { pkgInfo ->
                                val appInfo = pkgInfo.applicationInfo
                                val appLabel = appInfo?.let { pm.getApplicationLabel(it).toString() } ?: pkgInfo.packageName
                                val installerPackage =
                                    try {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            pm.getInstallSourceInfo(pkgInfo.packageName).installingPackageName
                                        } else {
                                            @Suppress("DEPRECATION")
                                            pm.getInstallerPackageName(pkgInfo.packageName)
                                        }
                                    } catch (e: Exception) {
                                        null
                                    }

                                val minSdk =
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                        appInfo?.minSdkVersion
                                    } else {
                                        null
                                    }
                                val targetSdk = appInfo?.targetSdkVersion

                                AppBackupItem(
                                    name = appLabel,
                                    packageName = pkgInfo.packageName,
                                    versionName = pkgInfo.versionName ?: "",
                                    versionCode = PackageInfoCompat.getLongVersionCode(pkgInfo),
                                    firstInstallTime = pkgInfo.firstInstallTime,
                                    lastUpdateTime = pkgInfo.lastUpdateTime,
                                    installer = installerPackage,
                                    minSdkVersion = minSdk,
                                    targetSdkVersion = targetSdk,
                                )
                            }.sortedBy { it.name.lowercase(Locale.getDefault()) }

                        val now = System.currentTimeMillis()
                        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                        val backup =
                            AppListBackup(
                                device =
                                    DeviceBackupInfo(
                                        manufacturer = Build.MANUFACTURER,
                                        brand = Build.BRAND,
                                        model = Build.MODEL,
                                        device = Build.DEVICE,
                                        product = Build.PRODUCT,
                                        androidVersion = Build.VERSION.RELEASE,
                                        sdkInt = Build.VERSION.SDK_INT,
                                        exportTimestamp = now,
                                        exportDate = dateFormat.format(Date(now)),
                                    ),
                                appCount = backupApps.size,
                                apps = backupApps,
                            )

                        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                            OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
                                val gson = GsonBuilder().setPrettyPrinting().create()
                                gson.toJson(backup, writer)
                            }
                        }
                        true
                    } catch (e: Exception) {
                        false
                    }
                }
            isExportingAppList.value = false
            Toast.makeText(
                context,
                if (success) R.string.msg_backup_app_list_success else R.string.msg_backup_app_list_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}

class YourAndroidActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppRoutes.redirectToMain(this)
    }
}

@Composable
fun YourAndroidContent(
    deviceInfo: DeviceInfo,
    hasRunStartupAnimation: Boolean,
    onAnimationRun: () -> Unit,
    backupAppListLauncher: androidx.activity.result.ActivityResultLauncher<String>,
    viewModel: YourAndroidViewModel,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val scrollState = rememberScrollState()
    val view = LocalView.current
    var isStartupAnimationRunning by remember { mutableStateOf(hasRunStartupAnimation) }
    val headerState = rememberPullTitleHeaderState(minHeight = 320.dp, maxHeight = 480.dp)
    val androidLogoRes = remember(deviceInfo) { DeviceImageMapper.getAndroidLogo(deviceInfo) }

    LaunchedEffect(hasRunStartupAnimation) {
        if (!hasRunStartupAnimation) {
            isStartupAnimationRunning = true
            onAnimationRun()
        }
    }

    val contentAlphaState =
        animateFloatAsState(
            targetValue = if (isStartupAnimationRunning) 1f else 0f,
            animationSpec = tween(durationMillis = 400, delayMillis = 0, easing = EaseOut),
            label = "contentAlpha",
        )

    val contentOffsetState =
        animateDpAsState(
            targetValue = if (isStartupAnimationRunning) 0.dp else 40.dp,
            animationSpec =
                tween(
                    durationMillis = 400,
                    delayMillis = 0,
                    easing = FastOutSlowInEasing,
                ),
            label = "contentOffset",
        )

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .edgeScrim(
                    height = with(LocalDensity.current) { 150.dp.toPx() },
                )
                .nestedScroll(headerState.nestedScrollConnection)
                .verticalScroll(scrollState)
                .padding(
                    top =
                        contentPadding.calculateTopPadding() +
                            WindowInsets.statusBars
                                .asPaddingValues()
                                .calculateTopPadding(),
                    bottom = 150.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PullTitleHeader(
            title = deviceInfo.deviceName,
            state = headerState,
            expandableContent =
                if (androidLogoRes != 0) {
                    {
                        Icon(
                            painter = painterResource(id = androidLogoRes),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(1f)
                                    .padding(vertical = 12.dp)
                                    .graphicsLayer {
                                        alpha = contentAlphaState.value
                                        translationY = contentOffsetState.value.toPx()
                                    },
                        )
                    }
                } else {
                    null
                },
            tab = DIYTabs.YOUR_ANDROID,
        )

        DeviceHeroCard(
            deviceInfo = deviceInfo,
            contentAlpha = { contentAlphaState.value },
            contentOffset = { contentOffsetState.value },
        )

        val isExportingAppList by viewModel.isExportingAppList
        Button(
            onClick = {
                HapticUtil.performUIHaptic(view)
                val timeStamp =
                    SimpleDateFormat(
                        "yyyyMMdd_HHmmss",
                        Locale.getDefault(),
                    ).format(Date())
                backupAppListLauncher.launch("app_list_backup_$timeStamp.json")
            },
            enabled = !isExportingAppList,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .graphicsLayer {
                        alpha = contentAlphaState.value
                        translationY = contentOffsetState.value.toPx()
                    },
        ) {
            if (isExportingAppList) {
                LinearWavyProgressIndicator(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(12.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f),
                )
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_save_24),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                TranslatableText(R.string.action_backup_app_list)
            }
        }
    }
}
