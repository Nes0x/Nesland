# Architecture & Data Flow Overview

Nesland uses Jetpack Compose, Material 3 Expressive and MVVM. The standalone app includes its own Island engine, Builder, diagnostics and integrations.

## Island rendering and playback

Resolve remote cell images before allocating compact space. The provider owns its cell names, so the renderer scopes each to its item and slot. A missing image with no text contributes no cell. A solo cell needs a primary cell. The line and expanded view remain independently addressable. When an inline preview loses its source, cancel the timer before a replacement can reuse the same key.

The compact layout owns the shell only when the camera, primary content or feedback needs it. A standalone bubble keeps its own surface throughout entry and exit. During a transition, only the current owner handles gestures. Release outgoing frames and queue callbacks on exit. The overflow dot exists only while the current slot budget requires it. A literal dot in user text always remains valid.

The playback overlay keeps a fixed measured row for its cover, two text lines and pause control. IslandMotion drives a moving, rounded clip at draw time. A new song from the same player reuses the window and briefly contracts the outline. Late artist data and cover refreshes keep the same deadline. A normal exit disables input immediately. Lock, permission loss and service shutdown remove the window immediately.

## Optional indicators and match scores

The three sources are off by default. They use the regular source order, display policy, search, backup and automation settings. None requires Tasker or Shizuku.

- NFC is an optional hardware feature. The normal NFC permission lets the plugin read the adapter state. An adapter broadcast triggers a fresh read. The open action launches Android settings and never changes the adapter state.
- The other-profile indicator consumes the existing settled foreground package. It checks only that package through PackageManager and LauncherApps on a worker thread. A local copy, a quiet or inaccessible profile, an unverified result or a locked screen suppresses the icon. It does not infer a work identity from an app name, retain app lists or track separate Android users.
- The Google Sports plugin observes a revision counter for Google app notifications, listener connections and compatibility transitions. It reads current notifications and Nesland-owned snoozed updates only while enabled. The parser accepts text scores with match context, including two team rows. It drops group summaries, other users and secret content. Private scores stay hidden behind the keyguard. A cleared notification leaves the scoreboard. With Google Sports enabled, elapsed match time from the same notification does not create an extra progress indicator. The plugin never snoozes or dismisses notifications, reads screen contents or fetches scores from a server.

## Architectural pattern

Native selection lists share the bottom-sheet frame, selection row, search and confirmation footer in the design layer. App pickers adapt installed app icons and preserve immediate, single and staged rule selection semantics; categorized automation lists retain the same two-column category cards and wire values. Source settings classify configured sources using real feature prerequisites rather than live item presence, retaining editable inactive sources below enabled ones. The source index and priority editor use the shared FeatureDependencies map to hide sources whose controlling tools are disabled, independently of the Island switches and dock visibility. Reordering visible entries preserves hidden-tool flags. Compact-only native indicators may opt into opening on tap before the overview fallback, using the controller's existing open-request event. Rule source choices reuse the same availability and section rendering, with inactive options selectable and no implicit changes to enablement. All choice lists share small theme-tinted selection icons. Definitively blocked native features use the shared unavailableReason and rememberUnavailableFeatureFeedback contract for rows, search and deep links. Creator haptics uses an opt-in host capability check in the shared Kit; it preserves draft values and avoids repeated warning text. Native image sizes are additive Kit schema choices shared by Creator and the Tasker editor. The native renderer and preview use the same bounded size policy; existing provider assets, square geometry and default sizing remain unchanged. Settings disclosures reuse the Material 3 spatial motion through NeslandDisclosure and consistent rotating chevrons, including the spacing that appears with content. The modal sheet uses its own back dispatcher so category and search navigation follow the footer action without hiding the sheet.

- The UI observes ViewModels and settings. Shared components implement navigation, copy links, row explanations and permission prompts. The main Navigation3 host uses BottomBarHost and NeslandDetailDock for all standard details, including rules and diagnostics. Route-specific dismissal progress drives one animated title and back pill; a cancelled gesture restores it. External plugin editors retain their own activity stack. Horizontal navigation reuses the shared step recognizer in main dock and heading surfaces, tutorial and rule steps and Creator steps, with separate persisted app and Creator flags. The Island tab owns the defaults index and Sources owns visibility/bulk settings; display rules contain exceptions only. Legacy links resolve to those canonical screens.
- MainViewModel coordinates app and Island preferences; StatusBarIconViewModel, CaffeinateViewModel and LocationReachedViewModel handle their respective features.
- SettingsRepository holds preference access; domain controllers and Android services handle device state and privileged operations.
- IslandCoordinator connects sources and settings; IslandDisplayPolicy evaluates display rules; IslandController controls presentation. Notification visibility and popup timing are separate. Display defaults are the fallback; the shared policy resolves the first explicit presentation and source-app visibility independently using the existing rule priority. A target can additionally match whether the known source is the current foreground app. This is a relative condition on every override, not a second runtime settings store; rules with no condition keep their original priority. A single rule can specify a separate source-app presentation, grouping and notification overrides, inheriting unspecified properties from its ordinary behavior and then defaults. See [display rule contexts](DISPLAY_RULE_CONTEXTS.md). Screen exceptions remain non-combinable, and explicit Hidden or privacy restrictions are not bypassed. The same policy handles preview, live arrival, manual panels and owner-only deferral.

## Integrations

The sibling Island Kit composite build provides shared configuration, validation, Builder UI, Tasker plugin and SDK modules. Both clients use the same `BuilderLayout`, `BuilderPreviewSurface` and `BuilderDock`; the shared layout owns responsiveness and initial keyboard focus, while Nesland supplies its diagnostic action and native renderer. Nesland's own adapter maps local elements to the real Island surface, including display and haptic overrides. The separate TaskerIslandIntegration provider continues using the SDK/AIDL contract.

Native elements are stored locally through the integration registry and store. Built-in Island action commands route through an explicit authenticated native command schema to the live controller; transient presentation hiding is separate from saved custom deletion and resets on replacement. Provider-owned surfaces and source callbacks are not modified. Native lifecycle and interaction events classify by actual publisher source identity, observe the live coordinator, suppress synthetic/locked state, and keep native and custom correlation buffers separate. The plugin and general external control use separate access keys. See [Island automation API](ISLAND_API.md), [Island interactions](CARD_INTERACTIONS.md) and [external control](EXTERNAL_CONTROL.md).

Search pulses and novelty marks share rendered-surface alpha masking; highlight modifiers wrap the complete card, including heading and internal padding. The shared novelty modifier uses the rendered surface alpha as its mask, not a hardcoded corner radius. This preserves first/middle/last group geometry and animated selected shapes. Rendering allocates a bounded isolated layer only when a mark is active; multiple markers on one control resolve to one gradient.

Rule editor presentation is organized into What, When and How steps with one retained draft and the same rule model/store. The list shares its summary formatter with the editor; checker rendering separates effective results from the selected test context. Advanced values stay editable without changing their serialized representation.

The update summary is authored alongside the feature-highlight registry in append-only revision batches. A separate local read revision determines first-run-after-update visibility. A fresh installation shows the evergreen Welcome to Nesland catalog after onboarding; dismissal records the current read revision. Settings reopens the current release notes through the same shared bottom sheet, without mixing in the welcome guide. Reading notes and clearing feature highlights are independent and neither changes saved feature configuration.

## Notification lifetime

Grouped carousel selection uses a single action for tapping and navigating horizontally. The group browser consumes the eligible members in the current display order, shares row swipe interaction with the Quick panel, and requests actual native dismissal for the targeted key. A surrounding dismissal gesture targets the first member and does not eject the list; if that selected member disappears, the next eligible member takes focus. Removed content is never retained for an exit animation.

Native dismissal batches selected children and their clearable group header only when no unselected child remains. The group summary tracker recognizes count-only updates and bounds orphan-header cleanup to one retry within a short grace period.

NotificationListener extracts the Android post time once for both live and snapshot paths. The original sourcePostTime remains the identity check for delayed OTP actions. NotificationAge updates labels at minute boundaries and does not invalidate the UI when the displayed unit and count stay the same.

The notification listener coalesces progress updates at the first event’s 250 ms deadline. Numeric progress comes from Android extras. Ongoing progress notifications and recognized active Download Manager and Play Store transfer channels may use a spinner. A package name or a percentage in free text alone cannot promote a notification. Display rules, secret visibility, source toggles and disconnection remain authoritative. The notification listener has no visibility into a transfer that never publishes a notification.

Timer controls use the current notification action and the shared PendingIntent sender. A replacement or removal invalidates the old controls. The source clock decides the resulting state. Custom RemoteViews retain their own visible, enabled action handlers.

NotificationsPlugin separates edits, deferred alerts, visible replacements and new arrivals. PopupMode distinguishes previews, automatic cards and manual cards. PopupTimer uses Handler uptime and one cancellable task. Touch holds the remainder, quick reply arms a fresh interval while held, and manual expansion replaces any line deadline. The controller checks timer ownership after the manual expansion callback. Reading mode cancels the timer, preserves presentation for the selected entry and releases queued alerts when focus leaves. Retention and OTP copy feedback have separate deadlines.

## Shared entry and event flow

Both clients validate the wire fields before EntryRules applies a change. The native Brief policy retains the element tap when a page is removed. EntryLifetime reports only changed lists for persistence and preserves the identity of unchanged entries. Starting NeslandCardsPlugin installs the event listener before publishing saved elements and scheduling the next expiry. The isolated BuilderPreviewPanel has its own timers and never writes to the entry store. Empty compact drafts share the same preview-only dot renderer and policy across collapsed, gallery and test states, without dispatching simulated events for the placeholder. The preset review shares the tutorial Island renderer with synthetic inputs derived from the applied configuration. Its local frame centers the complete Island bounds and follows existing size motion, never changing live geometry or granting permissions.

CardEventData defines the six event fields. The Kit TaskerEventBuffer supports multiple reads within 60 seconds and bounds the native queue at 32 entries. The app supplies its own filter field, variable prefix, access checks and broadcast destination. See [the audit and verification notes](TECHNICAL_AUDIT.md).

## App automation

App automation is an additive native feature, separate from the existing Island contract. The typed catalog owns supported setting descriptors and operations, while App Tasker editors, protocol and access checks form the adapter boundary. App access is disabled until explicitly granted and uses a separate revocable credential; existing Island profiles never acquire settings access. Listen to actual setting changes and keep event correlation bounded; no periodic work or new services are required. See [App automation](APP_AUTOMATION.md).

## First run and migration

The onboarding flow is hosted above the app shell only when needed; fresh setup does not compose hidden screens. Settings replay preserves the user's onboarding and Builder state. Tutorial previews mount `IslandRoot` with the shared runtime layout spec and an isolated `IslandController` using synthetic items and local callbacks. Live publication, color and surface bridges, attachment access, live notification data, media/device actions and persistent expanded resize are disabled for the isolated session. The embedded viewport constrains physical geometry and backdrop blur, rather than duplicating the renderer. WelcomeNavigationState is the saveable owner of the current page and tutorial step; header and platform Back use the same reducer, including Navigation3 fallback while replay covers the app. Preferences use the existing settings methods. Essentials migration uses the existing config-share schema, checks installation and permission overlap locally, previews compatible sections and writes only the confirmed selection. See [onboarding and migration](ONBOARDING.md).

## Diagnostics and data

Settings and configuration files are local. Uncaught app exceptions generate local crash reports using LogManager; the Help section allows viewing, copying, sharing or clearing them. Reports are not sent automatically. Android ANRs and native process termination are not guaranteed to produce a report.

See [Structure](STRUCTURE.md), [Island](ISLAND.md) and [maintenance and regression checks](FORK.md).

## Release boundaries

The shared Kit owns the three automation package names and the explicit query dispatcher. The native app keeps separate Island and App credentials and authorization. The standalone companion keeps its published wrappers and Essentials adapter. A lookup nonce alone is insufficient to fetch an event in secure mode.

App surfaces use a cached gradient and menu dimming. Media text masks, backdrop effects and progressive Island edges have their own runtime policies. Retired UI preferences are filtered from incoming and outgoing backups. The welcome guide and release summary are independent of feature highlights and version codes.

Read [the release audit](RELEASE_AUDIT.md) before changing signing, release discovery or provider handoff.
