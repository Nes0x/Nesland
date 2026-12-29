/*
 * Copyright (c) 2026 sameerasw.com
 * License: MIT License
 *
 * Feature Module: UI Modifiers
 * File: WhatsNewModifier.kt
 * Description: Subtle accent gradient marking new features and settings.
 */

package com.sameerasw.essentials.ui.modifiers

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.node.ModifierNodeElement
import com.sameerasw.essentials.ui.state.WhatsNewState

val LocalWhatsNewScope = staticCompositionLocalOf<String?> { null }

private sealed interface NewnessTarget {
    fun isActive(scope: String?): Boolean

    data object Active : NewnessTarget {
        override fun isActive(scope: String?) = WhatsNewState.showHighlights
    }

    data class Setting(val key: String, val featureId: String?) : NewnessTarget {
        override fun isActive(scope: String?) = WhatsNewState.isNewSetting(featureId ?: scope, key)
    }

    data class Feature(val featureId: String) : NewnessTarget {
        override fun isActive(scope: String?) = WhatsNewState.isNewFeature(featureId)
    }
}

// Mark the modifier chain so an explicit novelty flag and a search highlight on one row
// contribute at most one accent overlay, even if they refer to different setting keys.
private data class NewnessMarker(val target: NewnessTarget) : ModifierNodeElement<NewnessMarkerNode>() {
    override fun create() = NewnessMarkerNode()
    override fun update(node: NewnessMarkerNode) = Unit
}

private class NewnessMarkerNode : Modifier.Node()

private fun Modifier.markNewness(target: NewnessTarget): Modifier {
    val earlier = foldIn<List<NewnessTarget>>(emptyList()) { targets, element ->
        if (element is NewnessMarker) targets + element.target else targets
    }
    return then(NewnessMarker(target)).composed {
        val scope = LocalWhatsNewScope.current
        if (!target.isActive(scope) || earlier.any { it.isActive(scope) }) {
            Modifier
        } else {
            newnessOverlay()
        }
    }
}

/** Static accent mark, independent of temporary search highlighting and scroll position. */
fun Modifier.whatsNewGlow(active: Boolean): Modifier =
    if (!active) this else markNewness(NewnessTarget.Active)

fun Modifier.whatsNewSetting(key: String, featureId: String? = null): Modifier =
    markNewness(NewnessTarget.Setting(key, featureId))

fun Modifier.whatsNewFeature(featureId: String): Modifier =
    markNewness(NewnessTarget.Feature(featureId))

@Composable
private fun newnessOverlay(): Modifier {
    val color = MaterialTheme.colorScheme.primary
    return Modifier
        // The real ListItem/Surface (including its animated checked shape and group clip)
        // is the mask. Only marked controls allocate a layer; unmarked controls remain unchanged.
        .renderedSurfaceOverlay {
            val glow = Brush.horizontalGradient(
                0f to color.copy(alpha = 0.30f),
                0.45f to color.copy(alpha = 0.15f),
                1f to color.copy(alpha = 0f),
                startX = 0f,
                endX = (size.width * 0.85f).coerceAtLeast(1f),
            )
            onDrawWithContent {
                drawContent()
                drawRect(brush = glow, blendMode = BlendMode.SrcAtop)
            }
        }
}
