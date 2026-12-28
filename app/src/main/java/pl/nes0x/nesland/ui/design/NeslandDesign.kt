package pl.nes0x.nesland.ui.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import pl.nes0x.taskerislandintegration.design.DockDimensions
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.core.cards.IconToggleItem
import com.sameerasw.essentials.ui.modifiers.CopyLinkHost
import pl.nes0x.nesland.R

/**
 * Shared geometry tokens for the Nesland shell. Screen content uses the shared
 * Material 3 Expressive components (RoundedCardContainer, FeatureCard, IconToggleItem)
 * with the same 24 dp corners, rounded icons and section headings as the Island page.
 */
object NeslandTokens {
    val DockSideMargin = DockDimensions.SideMargin
    val DockCorner = DockDimensions.Corner
    val DockItemHeight = DockDimensions.ItemHeight
    val CardCorner = 24.dp
    val ScreenPadding = 16.dp
    val DockContentInset = 124.dp
    val RowMinHeight = 52.dp
    val SectionSpacing = 14.dp
    val RootSectionSpacing = 16.dp
    val SectionContentSpacing = 8.dp

    fun dockShape() = RoundedCornerShape(topStart = DockCorner, topEnd = DockCorner)
    fun pillShape() = RoundedCornerShape(percent = 50)
}

/** Shared scroll and spacing for the four standard root tabs. Builder has its own dock. */
@Composable
fun NeslandRootContent(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxSize().navigationStepSwipe(LocalRootNavigationSwipe.current)
            .verticalScroll(rememberScrollState()).padding(contentPadding)
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(NeslandTokens.RootSectionSpacing),
        content = content,
    )
}

/** Keep a section header and its content visually closer than adjacent root sections. */
@Composable
fun NeslandSectionGroup(
    spacing: Dp = NeslandTokens.SectionContentSpacing,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** Screen title matching the typography of the Island page. */
@Composable
fun NeslandScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    CopyLinkHost(modifier = modifier.fillMaxWidth(), title = title) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    }
}

/** Section heading placed above a [com.sameerasw.essentials.ui.core.containers.RoundedCardContainer]. */
@Composable
fun NeslandSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    titleRes: Int? = null,
) {
    CopyLinkHost(modifier = modifier.fillMaxWidth(), title = titleRes ?: title) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
        )
    }
}

/** Navigation row built on the shared [IconToggleItem] with the pastel circular icon badge. */
@Composable
fun NeslandNavRow(
    title: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    pastelIcon: Boolean = false,
    titleRes: Int? = null,
    descriptionRes: Int? = null,
) {
    IconToggleItem(
        iconRes = iconRes,
        title = title,
        description = description,
        titleRes = titleRes,
        descriptionRes = descriptionRes,
        pastelIcon = pastelIcon,
        showToggle = false,
        onClick = onClick,
        modifier = modifier,
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.rounded_chevron_right_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
    )
}
