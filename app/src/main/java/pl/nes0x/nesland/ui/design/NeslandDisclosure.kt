package pl.nes0x.nesland.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.nes0x.nesland.R

/**
 * Reveals settings from their header using the existing Material 3 spatial motion.
 * Any gap above the content belongs to the animated height, not the parent's arrangement.
 * Keep the header and this disclosure in a column with no gap between them.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NeslandDisclosure(
    expanded: Boolean,
    topGap: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            expandFrom = Alignment.Top,
        ) + fadeIn(),
        exit = shrinkVertically(
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(),
    ) {
        Column(Modifier.fillMaxWidth().padding(top = topGap), content = content)
    }
}

/** One rotating outline glyph for disclosures, using the same spatial motion as their content. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NeslandDisclosureChevron(
    expanded: Boolean,
    contentDescription: String? = null,
    size: Dp = 24.dp,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "disclosureChevron",
    )
    Icon(
        painter = painterResource(R.drawable.rounded_keyboard_arrow_down_24),
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(size).graphicsLayer { rotationZ = rotation },
    )
}
