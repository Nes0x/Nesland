package com.sameerasw.essentials.island.ui

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.data.repository.SettingsRepository
import com.sameerasw.essentials.island.state.CameraAnchor
import com.sameerasw.essentials.island.state.CameraGeometry

/** Shared appearance and geometry for the live window and isolated in-app examples. */
internal data class IslandLayoutEnvironment(
    val geometry: CameraGeometry,
    val density: Float,
    val isLandscape: Boolean,
    val powerSaving: Boolean,
    val thermalReduction: Boolean = false,
)

internal fun SettingsRepository.islandLayoutSpec(environment: IslandLayoutEnvironment): IslandLayoutSpec {
    val settings = this
    val (geo, density, isLandscape, powerSaving, thermalReduction) = environment
    val transparent = !powerSaving && settings.isIslandTransparencyEnabled()
    val screenWidthDp = geo.screenWidth / density
    val slotDp = geo.cameraSlotWidth / density
    val available = when (geo.anchor) {
        CameraAnchor.Center -> screenWidthDp - 16f
        CameraAnchor.Start -> screenWidthDp - (geo.centerX / density - slotDp / 2f) - 8f
        CameraAnchor.End -> geo.centerX / density + slotDp / 2f - 8f
    }.coerceAtLeast(slotDp * 3f)
    val alwaysBond = settings.isIslandAlwaysBondEnabled()
    val flatExpanded = !geo.hasCamera && settings.isIslandBondEdgeEnabled()
    val scale = if (flatExpanded) 1f else settings.getIslandExpandedScale().coerceIn(1f, 1.3f)
    val lineWidth = minOf(settings.getIslandMaxWidth(), available)
    val peekWidth = settings.getIslandPeekWidth().takeIf { it > 0f }?.let { minOf(it, lineWidth) } ?: lineWidth
    val expandedWidth = minOf(settings.getIslandExpandedWidth(), available / scale)
    val iconCustomMode = settings.getString(SettingsRepository.KEY_ISLAND_ICON_COLOR_MODE, null) == SettingsRepository.ISLAND_ICON_COLOR_CUSTOM
    val iconMaterialYou = settings.getBoolean(SettingsRepository.KEY_ISLAND_ICON_MATERIAL_YOU, true)
    return IslandLayoutSpec(
        cameraDiameter = (geo.diameter / density).dp,
        cameraGap = (geo.gap / density).dp,
        contentGap = (geo.contentGap / density).dp,
        verticalGap = (geo.verticalGap / density).dp,
        surfaceTop = (geo.surfaceTop / density).dp,
        lineWidth = lineWidth.dp,
        peekWidth = peekWidth.dp,
        expandedWidth = expandedWidth.dp,
        expandedCorner = settings.getIslandExpandedRoundness().dp,
        expandedPadding = settings.getIslandExpandedPadding().dp,
        expandedTopPadding = settings.getIslandExpandedTopPadding().dp,
        expandedOffsetY = settings.getIslandExpandedOffsetY().coerceIn(0f, 120f).dp,
        expandedBottomPadding = settings.getIslandExpandedBottomPadding().dp,
        expandedScale = scale,
        carouselScale = settings.getIslandCarouselScale().coerceIn(0.6f, 1.6f),
        fontScale = settings.getIslandFontScale().coerceIn(0.8f, 1.3f),
        expandedOutset = (expandedWidth * (scale - 1f) / 2f).dp,
        cameraAnchor = geo.anchor,
        cameraPresence = if (geo.hasSlot) 1f else 0f,
        cameraContentHeight = (geo.cameraContentHeight / density).dp,
        landscape = isLandscape,
        bondEdge = alwaysBond || (!geo.hasCamera && settings.isIslandBondEdgeEnabled()),
        swipeDismiss = settings.isIslandDismissibleEnabled(),
        bondKeepGap = alwaysBond && geo.hasSlot && settings.isIslandBondKeepGapEnabled(),
        bondRemoveGap = alwaysBond && geo.hasSlot && !settings.isIslandBondKeepGapEnabled(),
        bondScale = settings.getIslandBondScale(),
        bondFlatExpanded = flatExpanded,
        balanceCompact = settings.isIslandBalanceCompactEnabled(),
        dismissDown = settings.getIslandDismissDirection() == SettingsRepository.ISLAND_DISMISS_DOWN,
        gestureHints = settings.isIslandGestureHintsEnabled(),
        neuralExpressive = transparent && settings.isIslandNeuralExpressiveEnabled(),
        neuralExpressiveAlways = settings.isIslandNeuralExpressiveAlwaysEnabled(),
        glowIntensity = if (settings.isIslandShowGlowEnabled()) settings.getIslandGlowIntensity().coerceIn(0f, 2f) else 0f,
        glowSize = settings.getIslandGlowSize().coerceIn(0.25f, 2f),
        glowRim = settings.isIslandGlowRimEnabled(),
        glowColor = if (settings.isIslandGlowDynamicEnabled()) null else {
            runCatching { Color(AndroidColor.parseColor(settings.getIslandGlowColor())) }.getOrNull()
        },
        transparency = transparent,
        backdropBlur = transparent && settings.isIslandBackdropBlurEnabled(),
        backdropBlurRadius = settings.getIslandBackdropBlurRadius().coerceIn(5f, 120f).dp,
        transparencyIntensity = settings.getIslandTransparencyIntensity().coerceIn(0.25f, 5f),
        progressiveBlur = transparent && !powerSaving && settings.isIslandProgressiveBlurEnabled(),
        exactProgressiveBlur = settings.isIslandExactProgressiveBlurEnabled() && !thermalReduction,
        progressiveBlurStrength = settings.getIslandProgressiveBlurStrength(),
        progressiveBlurReachDp = settings.getIslandProgressiveBlurReach(),
        reducedVisualCost = settings.isReducedVisualCostEnabled() || thermalReduction,
        maxExpandedHeight = if (isLandscape) ((geo.screenHeight - geo.surfaceTop) / density - 12f).dp else Dp.Unspecified,
        outlineColor = if (settings.isIslandBorderOutlineEnabled()) {
            runCatching { Color(AndroidColor.parseColor(settings.getIslandBorderOutlineColor())) }
                .getOrElse { Color(AndroidColor.parseColor(SettingsRepository.ISLAND_BORDER_OUTLINE_DEFAULT_COLOR)) }
        } else {
            null
        },
        outlineDynamic = settings.isIslandBorderOutlineDynamicEnabled(),
        outlineThickness = settings.getIslandBorderOutlineThickness().coerceIn(0.5f, 5f).dp,
        outlineHiddenWhenExpanded = settings.isIslandBorderOutlineHiddenWhenExpanded(),
        shadow = settings.isIslandShadowEnabled(),
        shadowBlur = settings.getIslandShadowBlur().coerceIn(0f, 48f).dp,
        shadowSpread = settings.getIslandShadowSpread().coerceIn(0f, 24f).dp,
        shadowOffsetY = settings.getIslandShadowOffsetY().coerceIn(-8f, 16f).dp,
        shadowOpacity = settings.getIslandShadowOpacity().coerceIn(0.1f, 1f),
        shadowDynamic = settings.isIslandShadowDynamicEnabled(),
        shadowInvertDark = settings.isIslandShadowInvertDarkEnabled(),
        shadowWhen = settings.getIslandShadowWhen(),
        pulseShadow = settings.isIslandPulseShadowEnabled(),
        pulseBlur = settings.getIslandPulseShadowBlur().coerceIn(0f, 48f).dp,
        pulseSpread = settings.getIslandPulseShadowSpread().coerceIn(0f, 24f).dp,
        pulseOffsetY = settings.getIslandPulseShadowOffsetY().coerceIn(-8f, 16f).dp,
        pulseOpacity = settings.getIslandPulseShadowOpacity().coerceIn(0.1f, 1f),
        pulseDurationMs = settings.getIslandPulseShadowDurationMs().coerceIn(300f, 4000f).toInt(),
        queueInline = !settings.isIslandSecondaryBubbleEnabled(),
        bubbleOnRight = settings.getIslandSecondaryBubbleSide() == SettingsRepository.ISLAND_CAMERA_POSITION_RIGHT,
        splitBubbles = settings.isIslandSecondaryBubbleEnabled() && settings.isIslandSecondaryBubbleSplitEnabled(),
        iconColorCustom = if (iconCustomMode && !iconMaterialYou) {
            runCatching {
                Color(AndroidColor.parseColor(settings.getString(SettingsRepository.KEY_ISLAND_ICON_COLOR_CUSTOM, null) ?: "#FFFFFF"))
            }.getOrDefault(Color.White)
        } else {
            null
        },
        iconDynamic = !iconCustomMode,
        themedText = settings.getBoolean(SettingsRepository.KEY_ISLAND_THEMED_TEXT, false),
        chips = settings.getBoolean(SettingsRepository.KEY_ISLAND_CHIPS, false),
        iconMaterialYou = iconMaterialYou,
        wallpaperTone = settings.getIslandWallpaperTone(),
    )
}
