package pl.nes0x.nesland.ui.onboarding

import pl.nes0x.taskerislandintegration.translation.translationEditTarget
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sameerasw.essentials.translation.TranslatableText
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.essentials.ui.core.cards.SettingsIconBadge
import com.sameerasw.essentials.ui.core.containers.RoundedCardContainer
import com.sameerasw.essentials.ui.core.pickers.LanguagePicker
import com.sameerasw.essentials.ui.navigation.PredictiveBackAction
import com.sameerasw.essentials.viewmodels.MainViewModel
import pl.nes0x.nesland.R
import pl.nes0x.nesland.ui.design.NeslandTokens

enum class WelcomeEntry { FirstRun, Migration, Tutorial }



/** One host for first launch, settings migration and tutorial replay. Only first launch changes onboarding state. */
@Composable
internal fun NeslandWelcomeFlow(
    navigation: WelcomeNavigationState,
    viewModel: MainViewModel,
    onFinish: () -> Unit,
    onLogoPlaced: ((Rect?) -> Unit)? = null,
    logoAlpha: (() -> Float)? = null,
) {
    val page = navigation.page
    val firstRun = navigation.entry == WelcomeEntry.FirstRun
    fun back() { if (!navigation.back()) onFinish() }
    fun next() { if (!navigation.next()) onFinish() }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        // The import screen can consume Back while applying a confirmed migration.
        PredictiveBackAction(enabled = page == WelcomePage.Migration, onBack = ::back)
        when (page) {
            WelcomePage.Landing -> WelcomeLanding(
                viewModel = viewModel,
                onMigration = navigation::openMigration,
                onTutorial = navigation::openTutorial,
                onSkip = onFinish,
                onLogoPlaced = onLogoPlaced,
                logoAlpha = logoAlpha,
            )
            WelcomePage.Migration -> EssentialsMigrationScreen(
                viewModel = viewModel,
                firstRun = firstRun,
                onBack = ::back,
                onFinish = onFinish,
                onTutorial = navigation::openTutorial,
            )
            WelcomePage.Tutorial -> {
                NeslandTutorial(viewModel = viewModel, step = navigation.step, onFinish = onFinish, onBack = ::back, onNext = ::next)
                // The platform Back callback is registered after the tutorial content.
                // Keep it independent of the underlying shell/Navigation3 route.
                TutorialBackHandler(navigation, onExit = onFinish)
            }
        }
    }
}

@Composable
private fun WelcomeLanding(
    viewModel: MainViewModel,
    onMigration: () -> Unit,
    onTutorial: () -> Unit,
    onSkip: () -> Unit,
    onLogoPlaced: ((Rect?) -> Unit)?,
    logoAlpha: (() -> Float)?,
) {
    val installation = rememberEssentialsInstallation()
    val appLanguage by viewModel.appLanguage
    DisposableEffect(Unit) { onDispose { onLogoPlaced?.invoke(null) } }
    Box(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(NeslandTokens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(
                painterResource(R.drawable.ic_nesland_logo),
                contentDescription = null,
                modifier = Modifier.size(112.dp)
                    .alpha(logoAlpha?.invoke() ?: 1f)
                    .onGloballyPositioned { onLogoPlaced?.invoke(it.boundsInWindow()) },
            )
            TranslatableText(stringResId = R.string.welcome_nesland_title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            TranslatableText(stringResId = R.string.welcome_nesland_subtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Keep both paths side by side on normal phones; stack for narrow/large-font layouts.
                val stack = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.35f
                if (stack) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MigrationPath(Modifier.fillMaxWidth(), onMigration)
                        FreshPath(Modifier.fillMaxWidth(), onTutorial, onSkip)
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MigrationPath(Modifier.weight(1f).fillMaxHeight(), onMigration)
                        FreshPath(Modifier.weight(1f).fillMaxHeight(), onTutorial, onSkip)
                    }
                }
            }
            EssentialsConflictNotice(installation)
            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                LanguagePicker(selectedLanguageCode = appLanguage, onLanguageSelected = viewModel::setAppLanguage)
            }
            Spacer(Modifier.size(4.dp))
        }
    }
}

@Composable
private fun MigrationPath(modifier: Modifier, onMigration: () -> Unit) {
    WelcomePath(
        title = stringResource(R.string.welcome_migration_title),
        description = stringResource(R.string.welcome_migration_description),
        icon = R.drawable.rounded_download_24,
        modifier = modifier,
    ) {
        Button(
            onClick = onMigration,
            modifier = Modifier.translationEditTarget(R.string.welcome_migration_action).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) { Text(stringResource(R.string.welcome_migration_action), textAlign = TextAlign.Center) }
    }
}

@Composable
private fun FreshPath(modifier: Modifier, onTutorial: () -> Unit, onSkip: () -> Unit) {
    WelcomePath(
        title = stringResource(R.string.welcome_fresh_title),
        description = stringResource(R.string.welcome_fresh_description),
        icon = R.drawable.rounded_rocket_launch_24,
        modifier = modifier,
    ) {
        Button(
            onClick = onTutorial,
            modifier = Modifier.translationEditTarget(R.string.welcome_start_tutorial).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) { Text(stringResource(R.string.welcome_start_tutorial), textAlign = TextAlign.Center) }
        TextButton(onClick = onSkip, modifier = Modifier.translationEditTarget(R.string.welcome_skip_tutorial).fillMaxWidth()) {
            Text(stringResource(R.string.welcome_skip_tutorial), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun WelcomePath(
    title: String,
    description: String,
    @DrawableRes icon: Int,
    modifier: Modifier,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceBright,
        shape = RoundedCornerShape(NeslandTokens.CardCorner),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsIconBadge(iconRes = icon, colorKey = icon)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f, fill = false))
            actions()
        }
    }
}