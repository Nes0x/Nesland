package pl.nes0x.nesland.integration.host

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.sameerasw.essentials.translation.translatedStringResource as stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.sameerasw.essentials.island.model.IslandExpandedScope
import com.sameerasw.essentials.island.ui.IslandHaptics
import com.sameerasw.essentials.island.ui.IslandLayoutSpec
import com.sameerasw.essentials.island.ui.components.expandedCameraClearance
import pl.nes0x.islandkit.cards.configuration.CardKind
import pl.nes0x.nesland.haptics.IslandHapticTarget
import pl.nes0x.islandkit.cards.configuration.IslandConfiguration
import pl.nes0x.islandkit.cards.configuration.NativeImageSize
import pl.nes0x.islandkit.cards.configuration.expandedPages
import pl.nes0x.islandkit.cards.configuration.withPageDetails
import pl.nes0x.islandkit.cards.model.SurfaceContent
import pl.nes0x.islandkit.cards.model.SurfaceControls
import pl.nes0x.islandkit.cards.ui.R as KitR
import pl.nes0x.taskerislandintegration.surface.SurfaceDetails
import pl.nes0x.taskerislandintegration.surface.colorOf
import pl.nes0x.taskerislandintegration.surface.contrastingButtonText
import pl.nes0x.taskerislandintegration.surface.panelBackground
import pl.nes0x.taskerislandintegration.surface.panelButtonFill
import pl.nes0x.taskerislandintegration.surface.surfaceTextColor

/** Reserve only real/preview Island camera space, not detached attachment or gallery rows. */
internal fun nativeCardCameraInset(spec: IslandLayoutSpec?): Dp {
    if (spec == null) return 0.dp
    val hasCamera = if (spec.cameraContentHeight == Dp.Unspecified) {
        spec.cameraPresence > 0f
    } else {
        spec.cameraContentHeight > 0.dp
    }
    if (!hasCamera) return 0.dp
    val clearance = spec.expandedCameraClearance - spec.expandedOffsetY
    return if (clearance > 12.dp) clearance else 0.dp
}

/**
 * Renders the expanded card surface with real Island colors and controls.
 * Live Island expansion and the Card Studio preview both use this composable.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardSurfaceView(
    configuration: IslandConfiguration,
    kind: String,
    onGesture: (gesture: String, actions: String, identifier: String, value: String) -> Unit,
    modifier: Modifier = Modifier,
    scope: IslandExpandedScope? = null,
    scrollable: Boolean = false,
    backdrop: Color = Color.Black,
    accentFallback: Color = Color.White,
    reportLifecycleEvents: Boolean = scope != null,
    onInputFocusChanged: ((Boolean) -> Unit)? = null,
) {
    val controls = remember(configuration, kind) { SurfaceControls(configuration, kind == CardKind.BRIEF.wire) }
    val latest by rememberUpdatedState(controls)
    val gestureHandler by rememberUpdatedState(onGesture)
    val pages = remember(configuration["exp_pages"]) { configuration.expandedPages().orEmpty() }
    var pageIndex by remember(configuration) { mutableIntStateOf(0) }
    val currentPage = pageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
    val details = remember(configuration, currentPage, controls.showHeader) {
        val fields = pages.getOrNull(currentPage)?.let(configuration::withPageDetails) ?: configuration
        SurfaceContent(fields, controls.showHeader)
    }
    val backgroundColor = panelBackground(configuration["exp_bg"])
    val foreground = configuration.surfaceTextColor(backgroundColor, backdrop)
    val customAccent = colorOf(configuration["accent"])
    val accent = customAccent ?: accentFallback
    val buttonFill = panelButtonFill(accent, customAccent)
    val buttonText = contrastingButtonText(buttonFill, backgroundColor.compositeOver(backdrop))
    val buttonColors = ButtonDefaults.buttonColors(containerColor = buttonFill, contentColor = buttonText)
    val noRipple = remember { MutableInteractionSource() }
    val context = LocalContext.current
    val haptics = remember(configuration) { configuration.cardHapticOverrides() }

    if (reportLifecycleEvents) {
        val surfaceKey = configuration["key"].orEmpty()
        LaunchedEffect(surfaceKey) { gestureHandler("shown", latest.onShown, "", "") }
        DisposableEffect(surfaceKey) {
            onDispose { gestureHandler("hidden", latest.onHidden, "", "") }
        }
    }

    val scroll = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
    val cameraInset = nativeCardCameraInset(scope?.spec)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .clickable(interactionSource = noRipple, indication = null) {
                IslandHaptics.tap(context, target = IslandHapticTarget.CARD, override = haptics.background)
                gestureHandler("expanded_tap", latest.onTap, "", "")
            }
            // Keep the cutout clearance outside the scroll viewport so even scrolled
            // headers and controls cannot move behind the physical camera.
            .padding(top = cameraInset)
            .then(scroll)
            .padding(start = 16.dp, end = 16.dp, top = if (cameraInset > 0.dp) 0.dp else 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (pages.size > 1) {
            val previous = stringResource(KitR.string.page_previous)
            val next = stringResource(KitR.string.page_next)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Button(
                    onClick = {
                        IslandHaptics.button(context, override = haptics.button)
                        pageIndex = currentPage - 1
                        gestureHandler("page", latest.onPage, "", (pageIndex + 1).toString())
                    },
                    enabled = currentPage > 0,
                    colors = buttonColors,
                ) { Text("\u2039", Modifier.clearAndSetSemantics { contentDescription = previous }) }
                Text(stringResource(KitR.string.page_position, currentPage + 1, pages.size), color = foreground)
                Button(
                    onClick = {
                        IslandHaptics.button(context, override = haptics.button)
                        pageIndex = currentPage + 1
                        gestureHandler("page", latest.onPage, "", (pageIndex + 1).toString())
                    },
                    enabled = currentPage < pages.lastIndex,
                    colors = buttonColors,
                ) { Text("\u203a", Modifier.clearAndSetSemantics { contentDescription = next }) }
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SurfaceDetails(details, foreground, accent, NativeImageSize.fromWire(configuration[NativeImageSize.EXPANDED_FIELD]))
        }
        latest.inputHint?.let { hint ->
            var value by remember(configuration) { mutableStateOf("") }
            var inputFocused by remember { mutableStateOf(false) }
            val focusHandler by rememberUpdatedState(onInputFocusChanged)
            DisposableEffect(Unit) {
                onDispose {
                    if (inputFocused) focusHandler?.invoke(false)
                }
            }
            fun submit() {
                IslandHaptics.button(context, override = haptics.button)
                gestureHandler("input", latest.inputAction, "", value)
                if (latest.clearInput) value = ""
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    placeholder = { Text(hint, color = foreground.copy(alpha = 0.65f)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).onFocusChanged {
                        inputFocused = it.isFocused
                        if (focusHandler != null) focusHandler?.invoke(it.isFocused)
                        else scope?.setTextInput(it.isFocused)
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = foreground,
                        unfocusedTextColor = foreground,
                        cursorColor = accent,
                    ),
                )
                Button(onClick = ::submit, colors = buttonColors) { Text(latest.inputButton) }
            }
        }
        val buttons = latest.buttons
        if (buttons.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = latest.columns,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                buttons.forEach { button ->
                    val buttonHaptic = remember(button.haptic, haptics.button) { buttonHapticOverride(button, haptics.button) }
                    Button(
                        onClick = {
                            IslandHaptics.button(context, override = buttonHaptic)
                            gestureHandler("button", button.actions, button.identifier, button.value)
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        colors = buttonColors,
                    ) { Text(button.label, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

/** Compact in-process rendering for Brief cards configured to draw their own content. */
@Composable
fun CardBriefContentView(
    configuration: IslandConfiguration,
    accentFallback: Color,
    modifier: Modifier = Modifier,
) {
    val content = remember(configuration) { SurfaceContent(configuration, showHeader = false) }
    val background = panelBackground(configuration["exp_bg"])
    val foreground = configuration.surfaceTextColor(background, Color.Black)
    val accent = colorOf(configuration["accent"]) ?: accentFallback
    Column(
        modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SurfaceDetails(content, foreground, accent, NativeImageSize.fromWire(configuration[NativeImageSize.BRIEF_FIELD]))
    }
}
