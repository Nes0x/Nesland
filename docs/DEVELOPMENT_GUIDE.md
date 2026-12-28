# Development Guide

For Nesland development see [Contributing](../CONTRIBUTING.md) and the [regression map](FORK.md#fork-regression-map).

## Environment setup

Clone `https://github.com/Nes0x/Nesland.git` and use the sibling Island Kit checkout. Use Android Studio or the Gradle wrapper, JDK 21 (Amazon Corretto for the daemon), Python 3.11+ and the Android platforms specified by the modules. With Android CLI tools installed, `bash scripts/setup.sh` prepares missing SDK packages, tests and builds Debug. See [Codex setup](CODEX_ENVIRONMENT.md) and [verification](../AGENTS.md#verification).

Some device tests require [Shizuku](https://shizuku.rikka.app/) or root. For UI work check Material 3, dynamic color, dark mode, scalable text, accessibility labels and errors in both languages.

## UI defaults

Use the current Jetpack Compose and Material 3 Expressive screens as the reference. Start with the adjacent screen and shared `ui/core` components, not a new design system. Use the current Nesland screens as the reference.

- **Settings and modules:** Use rounded groups with comfortable space between sections. Reuse [`IconToggleItem`](../app/src/main/java/com/sameerasw/essentials/ui/core/cards/IconToggleItem.kt) for a normal setting and `RoundedCardContainer` for grouping. Keep a plain title and a short description when it adds meaning. The Island calendar switch intentionally has no subtitle. Keep hide, pause and restore distinct in confirmations.
- **Icons:** Reuse the project's Material-style rounded icons. Use a single semantic leading icon for a main setting or section, not another copy at every nested row or beside a switch that already conveys the action. Keep labels visible. Put status and actionable help next to the relevant control using [`MessageIcon`](../app/src/main/java/com/sameerasw/essentials/ui/core/cards/MessageIcon.kt) as described in [Settings messages](#settings-messages). Don't move required warnings or confirmations into optional help.
- **Theme and accessibility:** Use the existing Material color roles and shapes rather than fixed green or new color tokens. Verify light, dark, dynamic color and Pitch Black. Give icon-only buttons localized accessibility labels and a 48 dp touch target; decorative icons next to a label should not be announced twice. Keep actions readable at large font sizes and avoid using color alone for status.
- **Island-specific surfaces:** Reuse the existing Island/Brief layouts and distinguish icon or line previews from expanded content. Check wide and square cards against the [provider contract](ISLAND_PROVIDERS.md#6-brief-cards), and keep screen size and placement settings in mind. Check affected screens in English and Polish on a narrow device; record whether evidence is from previews, an emulator or a phone.
### Side-by-Side Debug Builds (Optional)

If you already have the signed release build installed and want to test a debug build without uninstalling it or losing data, select the **`sideBySide`** build variant in Android Studio or run:

```bash
./gradlew :app:installSideBySide
```

This builds with package ID `pl.nes0x.nesland.debug` and scopes the custom permission names in `AndroidManifest.xml` via `manifestPlaceholders` so both apps install side-by-side. It falls back to the debug variant for the local stub and shared libraries from the sibling Island Kit.

The `debug` and `release` build types use the `pl.nes0x.nesland` package ID and existing compatible permission names (including `com.sameerasw.permission.ESSENTIALS_AIRSYNC_BRIDGE`), and existing CI tasks like `assembleDebug` and `testDebugUnitTest` are unaffected. Note that signature-based integrations (such as AirSync and Wear OS companion pairing) won't match the `.debug` build unless paired with a matching build.

---

## Core Architectural & Development Principles

### 1. State Management & ViewModel Integration
- **Complete End-to-End Pipeline**: Ensure any new UI control or `FeatureRegistry.kt` entry is backed by a complete state flow:
  - Provide typed getter and setter methods in [`SettingsRepository`](../app/src/main/java/com/sameerasw/essentials/data/repository/SettingsRepository.kt).
  - Expose reactive state (`mutableStateOf`) and mutator functions in the corresponding ViewModel (e.g. `MainViewModel`, `NetworksViewModel`).
  - Connect the UI composable and `FeatureRegistry.onToggle` directly to these ViewModel methods.
- **Centralized Preference Keys**: Define all preference keys and helper accessors inside `SettingsRepository` to keep keys uniform and discoverable.
- **Database & Persistent Properties**: Maintain clean migrations for persistent properties to preserve built-in configuration export and import integrity.

---

### 2. Service Decoupling & Modularity
- **Preserve Shared Services**: Keep shared background services (such as `ScreenOffAccessibilityService`) lightweight and focused on their core responsibilities.
- **Use Dedicated Handlers & Controllers**:
  - Encapsulate feature-specific listeners (e.g. connectivity changes, sensor observers, audio events) in dedicated controllers or handlers under `domain/controller/` or `services/handlers/`.
  - Connect external events to shared services through clean adapters or listeners to maintain clear separation of concerns.

---

### 3. Privileged Execution & Error Feedback
- **Transparent Execution**: When executing shell commands (`ShellUtils.runCommand`), system APIs, or Shizuku binders:
  - Check command return codes and handle permission exceptions gracefully.
  - Provide clear UI feedback (such as guidance sheets, permission cards, or status indicators) if privileged execution cannot be completed.
- **Pre-Flight Permission Checks**: Verify required permissions (`WRITE_SECURE_SETTINGS`, Shizuku, Root, Accessibility) before initiating restricted actions.

---

### 4. Component Reuse & Design System
Leverage the rich design system components in `app/src/main/java/com/sameerasw/essentials/ui/core/` to maintain a consistent Material 3 Expressive interface:
- **Containers (`ui/core/containers/`)**:
  - `RoundedCardContainer`: Use for grouping related settings items.
  - `RoundedCardLazyContainer`: Use for scrolling list containers.
- **Cards & Settings Items (`ui/core/cards/`)**:
  - `IconToggleItem`: Use for standard toggle rows with an icon, title, description, and switch. Group related rows in `RoundedCardContainer` for consistent shapes.
  - `ConfigPickerItem`: Use for settings rows opening picker dialogs or bottom sheets.
  - `FeatureCard`: Use a plain accent icon by default. Only main Island, Tools, Integrations and Settings tab rows explicitly enable pastel backing, including the supported automation host list. Nested/expanded subcategories, tutorials, dialogs and Creator forms use unbacked outline-style icons; preserve real app logos, runtime Island symbols and semantic state colors.
  - `PermissionCard`: Use for consistent permission status displays and action triggers.
- **Pickers (`ui/core/pickers/`)**:
  - `SegmentedPicker`, `MultiSegmentedPicker`: Use for connected button groups with built-in tactile feedback.
- **Bottom Sheets (`ui/core/sheets/`)**:
  - `EssentialsBottomSheet`, `PermissionsBottomSheet`, `FeatureHelpBottomSheet`: Use for modal sheets and feature guidance. Every bottom-navigation help button opens the shared FeatureHelpBottomSheet with a feature title/icon, accurate copy/report links, rounded description and relevant required/conditional permission chips at the bottom. Diagnostics opens through `nesland://open/shell/builder/builder_diagnostics`.

> [!TIP]
Register every user-visible change in a new append-only WhatsNewRegistry revision. Use the existing whatsNewSetting/whatsNewFeature modifiers, scope the mark to the actual changed control, and propagate to the affected tab or feature. Acknowledgment is persistent and independent of APK version/name. The Settings clear action dismisses only already-registered revisions.

> Always check `ui/core/` before creating custom cards, list items, or containers to ensure visual harmony and maintainability.

---

### 5. Jetpack Compose & Material 3 Expressive Conventions
- **Top-Level Package Imports**: Place all class and symbol imports at the top of the file and reference items by their simple names.
- **Structured Grouping**: Group related settings into `RoundedCardContainer` blocks to maintain visual hierarchy.
- **Material 3 Expressive Theming**:
  - Use `surfaceContainer` for outer card containers and `surfaceContainerHigh` for modal bottom sheets.
  - Ensure compatibility with Dynamic Color and Pitch Black (pure `#000000` AMOLED) token palettes.
- **Supportive Disabled States**: When a feature is inactive or missing requirements, use `enabled = false` paired with `onDisabledClick` to present an explanatory guidance sheet.

---

### 6. Iconography & String Localization
- **String Resources**: Place all user-visible text in `app/src/main/res/values/strings.xml` and access them via `stringResource(R.string...)` or `context.getString(R.string...)`. Check existing entries first to avoid duplicates.
- **Drawable Resources**: Use rounded drawable resources (`R.drawable.rounded_*`) across UI elements.

---

### 7. Tactile Haptic Feedback (`HapticUtil`)
- **Interactive UI Feedback**: Integrate appropriate haptic responses on buttons, switches, sliders, segment pickers, and tiles using `HapticUtil` (`performUIHaptic`, `performVirtualKeyHaptic`, `performHeavyHaptic`, `performLightHaptic`).
- **Background Actions**: Use `HapticUtil.performHapticForService(context)` inside background services.
- **Feature Haptic Preferences**: Respect user-configured haptic profiles when available.

---

### 9. External Control
- To let automation apps and ADB control a feature, add a handler as described in [EXTERNAL_CONTROL.md](EXTERNAL_CONTROL.md).

---

### 10. Universal Search Integration (`FeatureRegistry.kt`)
- Register configurable settings in `FeatureRegistry.kt` using `SearchSetting(...)` entries.
- Attach `Modifier.highlight(highlightSetting == "key")` to composables so universal search can smoothly navigate to and highlight target items. The highlighted item is scrolled into view automatically, and `IconToggleItem`, `ConfigSliderItem`, `ConfigPickerItem` and `FeatureCard` get a "Copy link" long-press entry for that key. Custom rows can opt in with `Modifier.linkKey(key)` plus `rememberCopyLinkAction(modifier)`.
- Route to features with `Destinations.openFeature` / `Destinations.featureRoute` instead of building intents by hand.
- Deep links come for free: every feature gets `nesland://open/<feature-slug>/<setting-key>`, handled by `DeepLinks` and `DeepLinkActivity`. Run `DeepLinksTest` to catch slug collisions (fix with `DeepLinks.slugOverrides`); regenerate `docs/DEEP_LINKS.md` only with the explicit documentation update property. If a feature id is renamed, add the old slug to `DeepLinks.legacySlugs`.
- Rows in the app's own Settings tab are keyed in `AppSettingsRegistry`. Add new rows there and attach `Modifier.settingRow(key, highlightSetting)` so they show up in search and get a `settings/<key>` link.

---

### 11. Code Style & Technical Documentation
- Write clean, concise, and idiomatic Kotlin.
- Use clear, technical comments where complex architecture, system settings, or low-level hardware interactions benefit from explanation.

## Settings messages

Use an inline description only when the title does not make the behavior obvious. Write one short complete sentence (about 100 characters at most, preferably less). For explanations that apply to an entire group, use SettingsSectionDescription under the group heading rather than repeating them on individual rows.

| Content | Location |
| --- | --- |
| Essential purpose | Short inline description |
| Examples, dependencies, exceptions and detailed explanation | Unbacked accent question-mark help (MessageIcon) |
| Missing access, device limitations, unavailable source | Warning triangle |
| Failed operation | Error symbol |

Use an explicit short description and helpText for option rows with substantial detail. Shared settingsExplanation keeps short text inline and makes longer descriptions available without truncation. Prefer authored PL and EN summaries for complex settings. Preserve independent status messages and don't duplicate them in inline descriptions. Keep consent, destructive action confirmation, essential recovery instructions and security-critical notices visible. Permission cards keep their purpose, action and expandable feature list.

Check the icon and the original action independently, especially on disabled rows. Island element rows have no permanent subtitle. Show source problems after attempted activation or explicit enablement, not for normal idle or hidden content. Known unsupported hardware stays disabled; a tap opens a neutral severity dialog. Temporary permission and observation issues remain recoverable. All message dialogs use the shared expressive MessageDialog with Information, Warning or Error headings. Avoid technical wording when plain language is enough.

## English and Polish resources

Use the Kit labels for shared elements and actions. Override only Nesland-specific behavior or terminology. Keep %nesland_ variables, event names on the wire and user data unchanged. The automation guide reads resources from the active configuration.
