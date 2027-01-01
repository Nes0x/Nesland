# Changelog

## Unreleased

- Present a concise seven-topic 1.2.0 release summary, separate from individual feature highlights and previous releases.

- Organize display timing into shared preview, expanded view and icon panels, with a separate page for app-specific durations. Preserve existing settings, copied links and search behavior.

- Unify contextual help across settings and sources. Keep concise summaries visible, details in one contextual dialog, and real warnings prioritized.

- Review Playground setting changes by category and apply all or a selected subset. Keep unselected drafts isolated, reject stale reviews and unsupported settings, and never save sample activities.
- Default Island icon colors to the primary wallpaper theme accent while retaining explicit palette choices.

- Show the Daily overview and Vibrations master switches only on their parent settings pages. Unavailable child links lead back to the parent without repeating the master control. Distinguish bottom panels from pages using upward and rightward chevrons.

- Open complex settings categories as real detail pages and keep simpler groups as swipe-dismissable panels. Show animation controls directly on their page, so pickers no longer stack over category sheets. Preserve camera settings, master gates, search and Back navigation.

- Organize Daily overview, Visibility, Touch and gestures, and Vibrations into the shared categorized settings panels. Keep master switches, permission recovery, controls and older links intact.

- Organize Position and size into five category sheets and share the category panel component with Visuals. Keep preview controls and camera auto-alignment at page scope, and retain settings and deep links.

- Organize Island appearance into swipe-dismissable layout, colors, background, outline/light effects and animation panels. Preserve preview controls, setting keys, search and deep links.

- Simplify English and Polish text for Island settings, notification rules, permissions, diagnostics, backups and compatibility mode. Search still recognizes the previous names for Playground and Notification tracking.

- Keep manual compatibility pause responsive after reconnecting to the current settings store.
- Recover registered overlay layers after wake or a configuration change. Recheck touch and gesture windows independently and keep retries bounded by the current visibility and compatibility rules.
- Try Island settings and sample activities in Playground mode. Search opens the switch. Sample controls use local data, and leaving restores the latest live items and existing automation hides without saving the draft.
- Align countdowns with clock boundaries and keep unchanged timer items stable. Stop refreshing inactive samples and use alarm changes, expiry and recovery deadlines for the daily overview.
- Ignore unrelated number ranges in Google Sports, clear outdated learned matches on filter changes and recheck access for NFC and flashlight controls.
- Choose an automatic wallpaper color, primary, secondary, accent or neutral system palette role for Island icons and themed surfaces. Previews, shared presets and the in-place Playground use the same palette roles. Find this option alongside icon colors in Tasker. Older Android versions use available wallpaper and default palette colors.

- Reconcile selected status bar icon masks and static hiding after screen wake or unlock without clearing unrelated requests or repeating the density workaround. On an unlocked SystemUI that still visibly shows a requested hidden icon, replay that icon flag once. Respect the locked-only setting.
- Stop Wi-Fi, VPN and signal listeners when their features are off. Playground network samples use the selected filters without requesting phone access or reading live connections.
- Coalesce status bar preference and connectivity events, avoid unchanged smart icon blacklist and battery percentage writes, and run fallback network checks only when a smart rule is enabled. Explicit wake recovery still reads live state.
- Observe home wallpaper colors while the Island or a preview is visible. Apply the fixed palette consistently to glyphs, themed notification bubbles, colored capsules and their previews without recoloring photos or original app icons.

- Apply extraction presets in one edit, preview the matching notification and require a direct tap to open it. Respect parent channel visibility rules.
- Share alarm reads and refresh timing across the Island and daily overview. Stop showing expired alarms even during a slow lookup and reject contradictory alarm records.
- Centralize source status and alarm diagnostics in Errors and warnings. Reflect actual service connections and recheck access when confirming NFC and flashlight changes.

- Offer an explicitly confirmed experimental OFF-only Shizuku/Porter flashlight tap action for camera-restricted or read-only devices. Verify the current physical camera and torch state, send at most one compatible privileged request, and verify OFF; retain the camera and brightness safety blocks and report actual failed attempts in Island health.

- Present the complete multimedia source settings in the same swipe-dismissable panel as other sources. Keep the original media style carousel, existing options, preview action, and compatible deep links.

- Add a local flashlight capsule/line tap preference: expand, turn off on devices with safe native control, or open Quick Settings. Restrict destructive actions to actual source taps, and retain read-only hardware safeguards.
- Remove the redundant health-page introduction and use matching source icons in the detailed source status list.

- Add an optional authorized, read-only SystemUI flashlight state fallback for camera-restricted or unavailable native observation. Reject unknown states, retain hardware safety blocks on camera controls, and report unavailable privileged observation in Island health.

- Organize Errors and warnings around actual issues, diagnostic tools, and reports. Move crash reports and issue reporting out of Settings; redirect legacy links and contextual help shortcuts. Link missing permissions to their existing settings, and avoid duplicated capability and permission checklists.
- Keep an unchanged, verified alarm visible during refresh; publish only when its presentation or actual action changes. Clear invalid or expired alarms and respect a lost privileged connection.

- Centralize Island diagnostics in Errors and warnings, removing duplicate clock and custom-element tools and moving detailed blur checks to the health page. Legacy Creator diagnostic links open the health page.

- Invalidate the verified alarm cache after clock changes and clock-app exit; keep an explicitly enabled recovery session active through alarm replacement, cancellation and transient read failures. Refresh the Island and daily overview consistently.

- Choose an icon and opt in to opening the current notification by tapping a custom tracking pill; native learned sources remain unchanged.

- Recover genuine clock alarms on multi-profile devices only after verifying both pending-intent creators against the local clock app UID. Keep ambiguous and foreign-profile alarms hidden.

- Add an Island health panel with read-only capability and source checks, categorized errors, warnings and intentional restrictions, direct recovery actions, local crash reports, clock/element/frame diagnostics and a copyable summary without notification content.
- Use the verified next-alarm recovery path in both the standalone alarm indicator and daily overview, and allow a deliberate read-only Shizuku check when the standard API reports no alarm.
- Request NFC disable through the authorized Shizuku/Porter NFC service, fall back only when the interface is unavailable, and verify actual OFF rather than treating a transition as success.
- Add a dedicated three-step notification tracking rule editor, recommended and other notifications, optional matching text and ongoing-only filters, and per-rule previews. Existing learned source rules retain their behavior.
- Teach the Island a notification type from Google Sports, navigation, timers or live updates, preview the actual text and optionally extract a fragment using a safe regular expression and a custom template. Manage, pause, edit or forget learned types locally. Native recognized views take precedence.
- Evaluate alternative sports-score candidates instead of discarding the notification after the first unrelated number pair.

## 1.1.0

- Choose standard, large or extra large images independently for native expanded views and overview cards, with matching Creator and Tasker configuration and previews.

- Open Android NFC settings by default, or use an authorized Shizuku or Porter connection to switch NFC off on tap. Keep this choice local to the device.
- Filter Google scores by team name, choose visible details, set the final score window and choose between expanding and opening the notification.
- Round remaining time up to the deadline, stop idle timer work, invalidate obsolete actions and exclude duplicate transfer summaries. Bound icon caches by memory use and decode native body images off the main thread.
- Hide the break-before-opening, keep-screen-on and destination alarm sources while their controlling tools are off, preserving source settings and order.

- Keep clock and duration digits in stable columns and synchronize their rolling transitions.

- Add optional NFC and other-profile indicators and a Google Sports scoreboard from readable Google app notifications ([#13](https://github.com/Nes0x/Nesland/issues/13)). All three start off.

- Send the active clock notification action for timer controls and report expired actions.
- Refresh the Island during rapid downloads. Recognize ongoing installation progress without inventing a percentage.
- Wait for a successful navigation collapse before showing a preview. Keep the notification hold deadline independent of animation styles.
- Apply automation changes to the open motion settings and restore the content color fallback after switching palettes. Refresh themed app icons across active media sessions.
- Keep inactive tools in the source order editor. Show update notes on upgrades even when the previous welcome sheet was never dismissed.
- Allow pairing cancellation and distinguish a local verification failure from a provider refusal. Include build details in the optional compatibility report.

- Make wallpaper-based Island icon colors a direct choice alongside content-based and custom colors. Expose the selection and themed app icons to automation.
- Show a persistent explanation and copyable compatibility details when a provider rejects pairing, without overriding its trust policy.

- Show a dedicated Welcome to Nesland guide after first-time setup, with an evergreen overview of the app’s capabilities. Keep release notes and highlight acknowledgments independent.

- Configure inactive sources and other configurable switches without enabling them first; retain unavailable hardware warnings. Organize the default and individual Island animation styles in a single swipe-to-dismiss bottom sheet.

- Choose an installed clock app or the Android default for the Island time, overview and clock Live Update. Stop preferring Samsung unconditionally. Actual alarm items still open their originating app.

- Choose Celsius, Fahrenheit or the system temperature unit in Settings. Battery and device temperatures use the same setting.

- Share the playback glow between the player and its attachment, isolate previews, and skip animation frames for disconnected bubbles.
- Apply the selected opening style from the first frame and let a new drag or renewed focus interrupt automatic collapse.
- Keep media backgrounds and camera masks cached during pulses. Stop idle glow and stretch animations and preserve bubble connections when replacing content.
- Reduce unnecessary Island recomposition, geometry allocations and idle liquid-bridge animation work while preserving existing gestures and visual effects.
- Smooth the automatic Island collapse using a coordinated full-duration size transition and compact/expanded crossfade.
- Synchronize Island opening with measured geometry, avoid stacked opacity ramps and use a bounded opening transition.
- Choose one of five motion families: Smooth (with Classic, Spring, Quick, Glide and Minimal variants), Unfold, Bloom, Fusion and Reveal. Each uses distinct geometry or content choreography, independently of animation speed.
- Restore visible highlights on the exact updated settings and their navigation pages. Turn them off independently of release notes and hide the Dock badges.
- Set independent animation styles for opening, collapsing, appearing and disappearing, with the main style as the fallback.
- Keep the entire current release summary across consecutive test updates rather than replacing it with the latest batch.

## 1.0.1

- Remove inherited developer registration and unused branding assets, restore original MIT headers, and clarify independent ownership and attribution.

- The Island and quick panel follow your swipe. Reverse the gesture to keep the panel open, or preview closing it with Android’s Back gesture.
- Refine the return motion of bubbles and notification rows, including consecutive swipes. Ease into Back transitions on regular and split screens.
- Export edited strings to one contribution file and submit them through the shared Island Kit translation inbox.
- Translate missing settings, setup steps, display rules and editor controls across the 41 supported languages. Simplify permission and setup instructions.

## 1.0.0 (2026-12-28)

- Keep arrival and stop actions with their original trip. Suspend compass requests while the activity is paused.
- Clear private notification state on listener disconnect and reject stale text during extraction.
- Support translation from the full touch area of dock buttons, tutorial controls, previews, permission actions, migration, settings and dialogs and localize shared translation actions across all supported languages.
- Location alarms and the travel compass now use Android location providers without the bundled Google Play services client.
- Show a single comparison with Essentials after first setup. Reopen it in Settings. Start with no development badges.
- Create and test elements, customize display rules, configure compatibility behavior and edit labels locally.
- Preserve translation resource identity across permission details, dialog labels, selection sheets and shared catalog controls. Nested gestures do not activate the parent.
- Reconcile conversation messages with Android notification windows; do not restore withdrawn messages or replay older posts.
- Keep custom expanded content clear of the physical camera cutout, including when scrolling or using the compact view without a camera gap.
- Edit preset, tutorial, disclosure and Builder menu labels from their complete touch areas without triggering ordinary actions.
- Use the built-in Tasker/Locale plugin with Tasker, MacroDroid and Automate.
- Keep interface transitions and edge shading lightweight. Independent Island visual effects remain available.
- Respect the automatic update preference. Only offer recognized stable APKs and check identity before opening the Android installer.

## Development archive (before the first public release)

The entries below document engineering history only. Public notes are maintained in [RELEASE_NOTES.md](RELEASE_NOTES.md).

- Label the original notification shade as Shade (Essentials).

- Translate the whole Creator start, library and import buttons and the Settings update action. Settings reset holds open translation instead of deleting data while text editing is enabled.

- Replace automatic compatibility pauses with an independent own-accessibility suspension session. Ordinary app changes no longer reset Island data sources. Simplify the app policy to a single explicit switch and preserve manual recovery.

- Keep accessibility event batching enabled with compatibility protection. Extend translation targets to the navigation dock, integration host rows, help dialogs and full Creator export button surfaces; share context-menu focus styling.

- Hold a Creator row, tab, switch or label to translate it. Menu icons distinguish label and description edits. Existing local edits stay available in the shared Island Kit editor.

- Pause immediately on selected app events. Batch window changes and reuse confirmed identities so an ordinary app switch or Back with a matching window event does not restart Island notification sources. Require fresh evidence to resume.

- Open Creator sections and individual fields through search or a copied link without replacing the draft. Hold a label for available actions and compare the English source with a local translation.
- Search the same language sheet during setup and in Settings.
- Serialize window reads off the accessibility callback thread, discard stale replies and confirm self-disable before an optional Shizuku restore. Stop on service list conflicts.

- Keep root-verified foreground identity across transient accessibility snapshots of the same visible window, without bypassing compatibility protection for unknown or protected windows.

- Enable all 41 original locale choices with verified compatible community translations and English fallback for missing strings.
- Add local translation editing, persistent overrides, sequential missing-string review, and explicit XML export with GitHub browser contribution handoff.

- Center tutorial and preset previews from the current rendered Island frame, avoiding independent translation during collapse. Reuse an isolated preview viewport.
- Reuse one drag reorder editor for all Creator list controls across both hosts.

- Enable horizontal navigation across entire active tab and sequential step screens, with nested control gestures, long-press and text editing protected.
- Close the quick notification panel with an upward swipe across the panel surface, while scrollable lists retain their scroll gesture.

- Keep own-service recovery alive through unconfirmed exit transitions, serialize recovery attempts, and expose the last local restore outcome.

- Add a separate opt-in for own-accessibility recovery when other services are active. Preserve the current entries, detect observed conflicts, and explain the non-atomic system limitation.

- Optionally suspend only Nesland's accessibility service for selected apps and attempt recovery through authorized Shizuku after a verified exit. Preserve the existing overlay-only fallback and manual recovery.

- Check full backups before applying any editor, preserve exact integers and local credentials, and reject malformed files or duplicate keys.
- Keep unfinished drafts across tab changes, confirm replacements, validate native batch settings and report unavailable views. Preserve switch and pill identities even with a shared user ID.
- Recheck saved deadlines after a pause or clock change. Ignore stale host gestures and reject blank dynamic Tasker targets.

- Add per-app compatibility protection, explicit manual pause, a Quick Settings tile and an own-accessibility-service disable action with manual recovery. Remove the unused accessibility screenshot capability.
- Keep up to 32 active native overview cards instead of silently evicting older cards at four. Reject a new entry at capacity, preserve existing entries and retain the standalone provider limits.

- Offer the same vibration recovery dialog and Android settings shortcut on the Island settings card, search results and Creator.
- Put each Island event wildcard card first in its own section without changing event IDs.
- Respect explicit native overview card shapes in the Creator preview and runtime, including a single square card; inherit defaults only for the default or unresolved variable choice.

- Make ready-made configuration previews interactive with the actual Island, player, navigation and daily overview renderer. Keep sample data and effects isolated, animate the preview viewport, and shorten preset explanations.
- Accept explicitly shared Tasker XML in the existing migration review and open the converted copy in a verified Tasker import handler where supported; keep private local save as fallback.
- Dismiss eligible notifications in a group by swiping its header in the quick panel or expanded group list. Reuse Android-acknowledged dismissal and keep individual row and surrounding Island gestures distinct.
- Keep visible quick-panel content opaque through group and list size changes, collapse from its measured size, and animate group disclosure with shared IslandMotion.
- Animate the playback cue outline separately from fixed content with interruptible IslandMotion. Keep track changes within stable bounds and preserve in-progress dismiss gestures through metadata updates.
- Give rule disclosure headers and relevant text fields consistent accent glyphs in the editor, rule check and priority help.
- Use native Creator dependency blocks for disabled line presentation, genuinely intercepted compact-only holds and unavailable vibrations. Explain the reason, offer direct recovery settings, preserve drafts and keep the standalone companion unaffected.

- Convert supported Tasker Island Integration blocks in user-selected Tasker profile, task or project exports into a separately saved, reviewed Nesland copy. Preserve unrelated records and report unsupported blocks; never change live Tasker profiles automatically.
- Organize large App action, App state and App event catalogs into nested categories using the shared picker. Keep global search, back navigation and saved setting IDs consistent.

- Keep playback artwork, text and controls fixed while the Island outline moves. Retain the current track during transient metadata gaps.
- Release obsolete compact slots, bubble gestures and overflow dots. Preserve independent views and explicit user text.
- Align English and Polish controls, Tasker forms and field feedback. Add update highlights for revision 33.

- Replace the Nesland logo with the supplied new artwork, used by adaptive launcher icons, onboarding and About; provide a matching monochrome icon.

- Split the Island action and event catalogs into custom and built-in element sections. Add explicit temporary hide/restore commands for all native and own elements or eligible built-in sources, plus expand/collapse/peek for supported views; preserve existing custom clear and remove behavior.
- Add source-level visibility, expansion, shared touch/hold/open, accepted dismissal and queue advancement events, plus whole-Island shown/hidden and an explicit built-in wildcard. Preserve custom wildcard scope and private metadata protections.
- Support horizontal navigation swipes in appropriate main-tab and step-navigation areas, including the tutorial and rule editor. Independently control app and Creator navigation swipes from Settings > Interface; both default to enabled. Existing field, slider, preview and system Back gestures remain separate.
- Standardize truly unavailable feature rows: mute and block the feature, use one accessible warning and the same reason on tap, search and deep links. Keep existing preferences and useful inactive settings. Apply to hardware capabilities, unsupported Android features and system-disabled haptics, including Creator via a native opt-in host.

- Give selection lists small semantic theme-tinted icons and return to automation categories on system Back before dismissing the sheet.
- Keep playback banner text stationary while track and artwork change, including late artist metadata.
- Highlight the full actual setting card when navigating from search, including its heading and padding; retain existing deep links.
- Use the same empty compact dot in collapsed Creator preview, Views and Test without generating an automation event.
- Group rule element selection by the same configured source availability as the Sources page, keeping inactive elements selectable.
- Review ready-made configurations in a readable bottom sheet with a real, isolated Island example and concise bullet points; retain explicit confirmation and permission information.
- Center the full tutorial preview surface in its host and smoothly animate the preview frame height using existing Island motion timings.
- Reuse the shared top-anchored disclosure animation and rotating chevrons in permission, advanced, integration, provider and daily overview sections. Include inter-row gaps inside the animation rather than snapping at its end.

- Send plugin events and state refresh requests to MacroDroid and Automate alongside Tasker. Keep public broadcast details in Advanced.
- Clarify English and Polish guidance for source settings, rule priority, backup imports, preview tests and automation events.

- Combine element controls and source display defaults under Island > Sources. Keep existing links, priority, bulk editing and saved preferences. Match daily overview choices to available sources.
- Show spacing, preview and bubble controls in context. Summarize explicit rule effects and source-app overrides without repeating inherited values.

- Present a concise, bilingual What’s new? bottom sheet once after an installed update or new change revision; reopen it in Settings > Updates without changing feature highlights.

- Refresh display rule cards, the editor and checker: show concise What, When and How summaries, use a three-step editable draft, and disclose advanced filters and owner-app overrides only when needed. Preserve rule priority, identifiers and existing configurations.

- Match new-feature highlights to actual grouped and selected card shapes. Prevent stacked gradients on the same control and avoid extra layers on unmarked controls.

- Open the same grouped notification list from carousel taps and swipes. Swipe individual rows to dismiss them; the configured Island dismissal gesture removes the first visible member without closing the list while other members remain.

- Match the Island surface and compact-content motion in the playback banner, allow an upward swipe to dismiss only the banner, and preserve the overlay and artwork across buffering and equal-content refreshes. Continue to remove it immediately on privacy, permission or actual playback-stop changes.

- Present native single-choice, multi-choice and action selectors through a shared bottom sheet, search field and Material 3 row. Reuse it for display rules, app picking, categorized Tasker choices, backup flows, presets and Creator templates/projects; preserve confirmation and the companion host.
- Normalize displayed app and Island action, state and event names to sentence case and distinguish overview card taps from element taps. Keep automation identifiers and wire values unchanged.

- Group source display settings into enabled and inactive sections using actual feature prerequisites. Keep inactive source settings accessible and preserve the existing bulk-edit scope.

- Consolidate installed-app selectors into one searchable, sortable bottom sheet with native app icons, a system-app filter and shared rows. Preserve immediate settings changes, single selection and explicitly confirmed rule drafts, including previously selected unavailable apps.

- Show a small circular placeholder in the collapsed Creator preview of an empty enabled compact draft. Keep actual Island rendering and explicitly disabled compact views unchanged.

- Dismiss a native group header together with its final selected notification, preserving unselected and ongoing siblings. Recognize updated alert counts and allow one bounded cleanup of a recreated, unchanged orphan header.

- Animate permission explanations from their top edge and include the inter-section gap in the animated height, avoiding a final-frame jump when collapsing or reversing the expansion.

- Move the expandable Advanced and API settings below Help and Report a bug, preserving the existing controls and deep links.

- Separate the Builder preview gallery from interaction testing, display the last action and delivery result independently, and place optional real-event dispatch and explicit lifecycle controls in the test mode.
- Place the clear-new-feature-markings action within Updates immediately before Check for updates, preserving its search target and existing acknowledgement behavior.

- Center the leading icons against their labels and status pills in Diagnostics function rows.

- Animate the playback indicator using the Island motion timings for entry, same-player track changes and ordinary timeout dismissal. Remove the overlay immediately when privacy or capability conditions change.

- Use the common Island Kit Builder layout and dock, keep the form and diagnostics reachable in short windows, start keyboard focus on the selected step and use the shared feedback glyphs.

- Align English and Polish element names, tutorial steps, automation guidance and errors. Localize preview actions, sample notifications and travel status.

- Route standard detail pages through one animated Floating Dock host, including display rules, source settings, daily overview and diagnostics. Fade and collapse the title on Back, restore it on cancelled gestures and preserve dirty-draft confirmation.
- Remove the duplicate display-defaults index, source visibility menu and repeated battery percentage controls. Keep the Island tab and Sources as canonical entry points and preserve legacy links.
- Combine ordinary and source-app presentation, notification grouping and supported display options in a single rule with per-property inheritance and unchanged privacy restrictions.
- Display native plugin categories as responsive two-column icon cards with full labels, keeping search and option lists intact.

- Consolidate backup and configuration import/export into one Save and one Load workflow, with a choice of full or selected settings, automatic native format identification, explicit Essentials migration, and preserved old deep links.
- Use the main Floating Dock surface for all standard detail pages and overlay the scroll content with shared insets, resolving the opaque footer inconsistency in Daily overview and Diagnostics.
- Adapt selected Island upstream reliability and performance fixes: bounded icon caches and bitmap allocations, failed provider-bind cleanup, stable asymmetric split bubbles, liquid path safety and corner-camera spacing.
- Add category and channel conditions to display rules and apply compatible source-app rules to live updates; preserve normal Android notifications for excluded progress items.
- Support Samsung ongoing chronometers, hide empty calendar sections and use a permission-safe network display fallback.

- Allow relative source-app conditions on all display-rule overrides. Keep inherited presentation, privacy and legacy rules intact.
- Remove vertical novelty stripes while retaining subtle static highlighting and the clear action.
- Enrich the interactive tutorial with polished sample stages, finite animations, example notifications and editable native element samples.
- Add configurable group-count badges on Island notification icons, with a live preview and typed automation controls.
- Animate quick-panel dismissal feedback, retained row placement and preview size without delaying Android removal or retaining hidden content.
- Replace long native Tasker configuration dropdowns with a categorized, searchable full-height browser and shared dock navigation. Keep existing identifiers and companion behavior.
- Normalize main-tab layout, section spacing, card surfaces and typography through shared Nesland root components.
- Unify standard native and native-hosted Kit dialogs through a shared modal surface, neutral message titles, primary/destructive actions and bounded scrolling. Preserve fullscreen and platform dialogs.

- Make display rules exceptions to defaults, with independent inherited presentation and show/hide overrides while using the source app. Keep existing rule configurations and preview, manual panel and deferred notification behavior aligned.

- Use one tutorial step navigation for System Back and the header, and the same Island renderer for the isolated interactive tutorial preview.

- Separate App Action, App State and App Event from Island automation. Add an explicitly granted, revocable and typed setting catalog for the native plugin.
- Add explicitly selectable, privacy-preserving Island events for expansion, collapse, notification arrival and selected built-in activity transitions.
- Show a configurable number of previews in grouped quick notifications (default two), and open an expanded notification by tapping its content.

- Manual notification expansion starts the expanded duration. The panel and live alerts share the Android posting time.
- Restore pending element expiry when the Island starts. A type-only clear command removes entries of that type.
- Use the same command choices, event fields and entry transitions as the companion through Island Kit.
- Standalone Android app with a customizable Island, integrated element builder, local element library and automation plugin.
- Redesigned Island settings, display rules, notification panels, daily overview and vibration controls.
- English and Polish UI, local configuration import and export, independent app links and diagnostics.

- Native capsule and bubble placement, source defaults, real previews, direct haptic tests and drag reordering in the Builder.
- Consistent settings navigation, semantic help and warning icons, short descriptions and detailed help in both languages.
- Local crash reports with copy, share and clear actions, stable-release update checks and filtered daily overview activity settings.

- Activation-sensitive source warnings, hardware availability checks, and shared expressive information dialogs.

- Default line disabled for new native drafts and uniform capsule/bubble switch rows with inheritance and automation variables in the adjacent menu, without redundant default subtitles.

- Interactive preview for gestures and controls, optional live event dispatch, compact separated gesture editors, and sentence-case event labels.

- Removed decorative animated headers and their scroll interception, plus fullscreen navigation blur. Hidden Builder forms and preview collectors stop while drafts remain intact.
- Reduced redundant Island item emissions, carousel rebuilding, retained transition content and queued plugin refreshes. Added a private release-optimized performance build variant for device comparisons. Native Builder help and event summaries use the Nesland Tasker variable prefix.

- Added a first-launch migration/fresh-start choice, selectable compatible Essentials JSON import with coexistence warnings, and a visual interactive tutorial with optional presets, five animated demonstrations, optional customization and bottom dock navigation that can be replayed from Settings.
- Native compact cells now require renderable content before publication. Travel progress follows the active trip lifecycle and tool availability, preventing empty or stale capsules without suppressing intentional dots.

- Restricted pastel icon backgrounds to the main Island, Tools, Integrations and Settings tab rows. Nested settings, forms, help, diagnostics and tutorial icons follow the active accent or semantic state colors; removed duplicated status glyphs and standardized leading slots.

- Unified bottom-navigation help sheets with meaningful required and conditional permission chips and exact copy/report actions. Diagnostics has a direct Creator link.
- Replaced the nonfunctional privacy indicator switch with clear information about Android-managed camera and microphone access indicators.

- Added persistent, static new/changed feature highlights for settings, feature routes, Builder and dock tabs, with a single clear action and monotonically increasing change revisions.

- Added Minimal, Daily and Active configuration presets, a shared optional tutorial chooser, and named selective personal config export/import from Backup with explicit confirmation and validation.

No public release has been published from this project. Previous development history remains available in Git.
