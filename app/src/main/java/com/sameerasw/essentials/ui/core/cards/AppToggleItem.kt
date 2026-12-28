/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Core Components
 * File: AppToggleItem.kt
 * Description: Reusable core UI component for AppToggleItem.kt.
 */

package com.sameerasw.essentials.ui.core.cards

import pl.nes0x.nesland.ui.design.NeslandSelectionRow
import pl.nes0x.nesland.ui.design.SelectionStyle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R

private val GOOGLE_SYSTEM_USER_APPS =
    setOf(
        "com.google.android.apps.scone",
        "com.google.android.marvin.talkback",
        "com.google.android.projection.gearhead",
        "com.google.android.as",
        "com.google.android.contactkeys",
        "com.google.android.safetycore",
        "com.google.android.webview",
        "com.google.android.captiveportallogin",
        "com.google.ambient.streaming",
        "com.google.android.apps.pixel.dcservice",
        "com.google.android.apps.turbo",
        "com.google.android.apps.work.clouddpc",
        "com.google.android.apps.diagnosticstool",
        "com.google.android.apps.wellbeing",
        "com.google.android.documentsui",
        "com.google.android.odad",
        "com.google.android.gms",
        "com.google.ar.core",
        "com.google.vending",
        "com.google.android.apps.carrier.carrierwifi",
        "com.google.android.modulemetadata",
        "com.google.android.networkstack",
        "com.google.android.apps.safetyhub",
        "com.google.intelligence.sense",
        "com.google.android.apps.camera.services",
        "com.google.android.apps.nexuslauncher",
        "com.google.android.apps.pixel.support",
        "com.google.android.as.oss",
        "com.android.settings",
        "com.google.android.settings.intelligence",
        "com.android.stk",
        "com.google.android.soundpicker",
        "com.google.mainline.telemetry",
        "com.google.android.apps.messaging",
    )

@Composable
fun AppToggleItem(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    isChecked: Boolean = false,
    onCheckedChange: (Boolean) -> Unit = {},
    enabled: Boolean = true,
    onDisabledClick: (() -> Unit)? = null,
    showToggle: Boolean = true,
    onClick: (() -> Unit)? = null,
    icon: ImageBitmap? = null,
    packageName: String? = null,
    isSystemApp: Boolean = false,
    singleSelection: Boolean = false,
) {
    val systemTag = remember(packageName) { packageName != null && packageName in GOOGLE_SYSTEM_USER_APPS }
    NeslandSelectionRow(
        title = title,
        description = description,
        selected = isChecked,
        style = when {
            singleSelection -> SelectionStyle.SINGLE
            showToggle -> SelectionStyle.MULTIPLE
            else -> SelectionStyle.ACTION
        },
        onClick = {
            if (enabled) (onClick ?: { onCheckedChange(!isChecked) }).invoke()
            else onDisabledClick?.invoke()
        },
        enabled = enabled,
        modifier = modifier,
        leading = {
            if (icon != null) Image(
                bitmap = icon,
                contentDescription = title,
                modifier = Modifier.size(24.dp),
                contentScale = ContentScale.Fit,
            ) else Spacer(Modifier.size(24.dp))
        },
        titleAdornment = if (systemTag) {
            {
                Box(
                    modifier = Modifier.size(18.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.round_android_24),
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.surfaceBright,
                    )
                }
            }
        } else null,
    )
}
