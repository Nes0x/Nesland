# Island in Nesland

[Host architecture](ISLAND.md) · [Maintenance](FORK.md)

## Sources

Open **Island > Sources** and choose a view.

- **Elements** controls what appears and in which order. Use the gear next to an enabled element for its options. For example, open **Notifications** to choose how Android conversation bubbles affect previews.
- **Display** controls the lock screen, home screen and orientation for each source. Bubble, capsule and daily overview options appear where supported. Inactive sources remain editable below active ones.
- In **Display**, choose **Edit all sources** to apply selected defaults to compatible sources, including enabled add-ons. Leave the other fields unchanged and review the scope before confirming.

Global visibility, timing, bubbles and daily overview have their own entries on **Island**. Use **Display rules** for exceptions. For expanded view padding, open **Corners and spacing** in placement settings.

## Playback indicator and landscape gestures

The playback indicator in **Sources > Elements > Media** uses a small overlay below the configured camera area. After upgrading, allow display over other apps and notification access. The existing duration, new track, resume, excluded apps and optional pause button are preserved. The banner shares artwork and accent with the music pill. A tap skips only while the same player still supports Next. The separate Island line peek retains its original behavior.

In landscape, the selected gesture area is ready even if the status bar is hidden. A pull that starts while it is hidden must travel farther to open the panel. A short swipe from the native edge can reveal Android's bar without opening the Nesland panel. Once the bar is visible, a normal pull opens the selected panel. Below-bar placement reserves the physical top for Android. Some devices claim the first top-edge touch for the system; if so, use a second pull or start below the bar.

## Display rules


The list shows what each rule targets, when it applies and which settings it changes. Use the switch to pause a rule. Open **Test rules** to simulate the result without saving.

1. **What?** Choose elements and source apps. For notifications you can also filter by text, Android category or channel. Select one source app to pick a channel. Conversation channels use their parent when available. Unknown metadata cannot satisfy a specific filter.
2. **When?** Choose screen modes, foreground apps and whether the source app must be open or in the background. Relative conditions require known source and foreground apps. Choices within a field are alternatives. All specified fields must match.
3. **How?** Choose a view or keep the current one. Expand a section to change notification options, [source-app behavior](DISPLAY_RULE_CONTEXTS.md) or visibility exceptions. **Priority and defaults** explains inheritance. A name is optional.

Back moves to the previous step. Leaving a changed draft requires confirmation. Saving the same target replaces its rule. A static **Hide** rule for a Live activities source can restore ordinary Android notification handling. Context-dependent rules affect only the Island.

The policy sorts by source specificity first, then exact add-on item ID, offered view, foreground app, relative source-app condition, notification channel, notification category, notification text, group and screen mode (exact combination > full-screen state > orientation > any). The first matching explicit presentation wins, even Standard; inherited views fall through to the next explicit rule or the default. The first matching explicit source-app visibility choice independently wins, with Default inheriting the global policy. Grouping uses the first matching non-hidden rule with an explicit grouping choice. Both in-app panels retain the screen mode from opening while applying current rules and notification updates. Automatic landscape and fullscreen suppression do not hide manual panel rows. Owner hiding, explicit Hide rules and privacy restrictions still apply. Multi-select alternatives have the same priority as equivalent single selections; only the matching screen mode contributes specificity. Equal priorities retain the saved order. Landscape and fullscreen exceptions are taken from the first matching rule with an explicit presentation or screen exception, without combining screen exceptions across rules. Source-app visibility is independent: Show bypasses only owner suppression, and Hide applies it even when the global setting is off. Other restrictions still apply. Existing explicit presentations and SHOW/SHOW_OWNER legacy flags remain supported. WHEN_OWNER and WHEN_OTHER_APP are additive mutually exclusive target flags; older rules retain their unrestricted app context. An explicit Hidden winning presentation cannot be made visible by a source-app Show exception. The display preview tests this policy, not availability of the underlying service, lock screen, notification shade, foldable constraints or individual item restrictions.

The group icon, arrival pulse, Quick panel layout and Essentials carousel layout each inherit the first explicit choice in priority order. A pulse responds to a live message. Reopening the panel, refreshing the hub and receiving an edit do not generate another pulse. An app-icon rule can override themed icons or chat pictures once the displayed group reaches its chosen count. A single or separately displayed notification counts as one. Existing app-icon rules start at two; below the threshold the normal icon stays visible, and the notification image stays in the content. In the notification panel options under On Island, choose the group-count badge style (Off, High contrast or Accent color) and top or bottom right corner. The same compact badge in capsule, line, bubble and expanded strips counts only represented eligible notifications, is absent for one item or locked/concealed content and displays 99+ for larger counts without widening the icon. The accessibility description uses the exact count; Quick panel rows keep their existing count without a duplicate badge.

Layout choices apply after visibility filtering. Group by app keeps single rows. Groups only requires at least two eligible entries from the same package. Ongoing and explicitly separate notifications cannot form a group. The panel header expands to show individual actions. Tap a carousel group to list its members and choose a notification. Clear all applies to the represented entries, including collapsed groups. Android controls its own notification shade.

For **Icons only** rules covering notifications or the whole Island, choose **Notification icon placement**. Existing rules use the secondary bubble when enabled and fall back to the Island when disabled. Choose **Always on the island** to keep notification icons on the Island even when other items use the bubble. The selected notification determines placement for the stack.

Choose **Add-ons** and a source app such as Tasker Island Integration to target the provider without matching its Android notifications. Enter the exact, case-sensitive **Item ID** from the add-on (for example, `weather`, with no package prefix). The view filter matches what the item offers; one item can have both a pill and an expanded view. A rule with an ID or view filter can open a supported view when a new item arrives. Refreshing existing items or reconnecting does not open them again. Explicit Brief item rules show or hide cards in Brief without auto-opening a page.

Rules affect automatic requests; icons can still be opened manually when visible. Missing line/expanded content cannot be fabricated. Hidden entries are filtered individually, including mixed notification stacks.

Examples:
- In fullscreen, choose Notifications + a specific messenger + One line; enable the full-screen exception to show that messenger despite default fullscreen hiding.
- Choose a foreground video app and Entire Island + Icons only to reduce automatic popups while watching.
- Select a source app and Hide to filter it from Island without cancelling its Android notification.

## Notifications

Under **Conversations and repeats**, turn on **Group conversation messages** to show current messages and recognized edits in one conversation. Structured Android message windows replace local history; only notifications without native message metadata use a bounded fallback history. **Show separately** prevents grouping different notifications in the layout; it no longer disables history for one recognized conversation. Explicit **Group** rules still enable history for their matches. When a messaging app changes the timestamp, the Island checks the sender and surrounding messages. A single message with a new timestamp and no matching history can still appear as new. **Queue and timing** links to **Timing** for touch pause, app durations and icon retention. Android bubble filtering is under **Which notifications**.

With grouping enabled, a correction can follow a changed Android notification key when the app supplies the same conversation shortcut. An edit keeps the original position in the hub and pending queue. If the update also includes a new reply, only the reply is appended. Older Android posts and regressed message timestamps cannot replay a newer popup. A verified active snapshot may quietly replace the current window, including withdrawing messages.

Select **Quick panel** as the preferred panel and assign **Touch and hold** to it. Hold a notification icon on the Island. Grouped rows show the count and up to the configured number of message previews. Set the number under the Quick panel options (0-5; default 2); zero keeps the count-only view. Tap a group or a collapsed individual row to reveal details. Tap the content of an expanded notification to open that specific notification, or use its collapse control to return to the compact list. The icon remains an open shortcut. The cross removes one notification from Android, and Clear all applies only to dismissible entries in the list, including those off screen. Dismissal feedback and stable row movement are animated at the configured motion speed; the actual clear request is dispatched immediately, and content removed by Android or privacy rules is not retained for an exit animation. The panel is unavailable when content is concealed on the lock screen.

Open the Island notification settings. The fork separates queue lifetime from visibility. Hidden entries may reappear when conditions change; stable strip ordering is preserved while a card is open. The queue prefers evicting archived hub entries over waiting live messages or the open card.

- **Group conversation messages** (off by default): show current messages in one conversation card and restart its display timer only for new arrivals; detection depends on notification metadata.
- **Don't repeat shown notifications** (on): avoid replaying active notifications already displayed.
- Touch pause (on): holding a notification pauses the monotonic countdown, resuming remaining time on release. A replacement during a hold receives its full duration afterward.
- Quick reply pauses automatic collapse while you write, even with touch pause disabled. Sending or cancelling restarts the timer. The card can still disappear if the app removes the notification.
- Automatic previews use the preview duration or the app override (2 to 60 seconds), including a preview shown as a card. One-time codes retain their own duration.
- Opening a notification yourself starts the full expanded duration. Zero disables automatic collapse. The reading preference also protects a manually opened conversation from interruption by new alerts.
- Show time uses Android posting time. The event time is a fallback if the post time is unavailable or in the future.
- Bubble mode: show (default), open (hide suppressed/open bubbles), all (also keep other bubble notifications hub-only while unlocked). Suppressed bubbles are hidden in open/all modes. Locked-device behavior and other filters still apply.

These controls do not replace Android's notification permissions, DND or app-level settings.

## Built-in sources

Timer/stopwatch detection handles supported clock notification formats and custom views; timer options can include screen recording. Calendar reports missing permissions/no matching events, flashlight reports unsupported/unavailable/observation problems, and navigation distinguishes waiting and Android Auto suppression. Availability varies by device and notification implementation. Flashlight monitoring remains disabled when the device is restricted for camera safety or lacks flash hardware. Bluetooth elements cannot be enabled on devices without Bluetooth support. The source list shows activation issues only after an attempt or explicit enablement; idle and intentionally hidden sources are not errors.

## Providers and automation

Nesland includes one automation plugin for actions, queries, states and Island events. It uses the Locale/Tasker plugin standard, so it works in Tasker, MacroDroid, Automate and other compatible apps. Open the **Integrations** tab for the allow-open switch, supported app status, external control token and the collapsible setup guide. Tasker actions and conditions work through the standard edit and execution intents. Island events use the Tasker event extension (`net.dinglisch.android.tasker.ACTION_EDIT_EVENT`) and work in hosts that support plugin events. Nesland adds the plugin access token automatically when you save an action; keep shared flows private.

Install [Tasker Island Integration](https://github.com/Nes0x/TaskerIslandIntegration) separately and approve its Island provider in the host. The fork's SDK adds optional expandedTimeoutMs and onExpandedTimeout on IslandItemPayload and onDismiss in IslandInteractionsPayload. See [provider contract](ISLAND_PROVIDERS.md#fork-provider-extensions). General external controls are a different interface ([External Control](EXTERNAL_CONTROL.md)).

Items published by Tasker Island Integration stay visible while the app is open, even when Island hides content from the foreground app. Screen settings and explicit display rules still apply.

## Troubleshooting

If Island is missing, verify accessibility service, source permission, enabled source, screen state and display rule preview. For notifications check notification listener access, app filters, bubbles and conversation settings. For Tasker verify provider approval, that the provider publishes an item and that rules do not hide external integrations. Report Android version, device, fork build, reproduction and relevant settings; redact personal notification data.

See the [fork regression map](FORK.md#fork-regression-map).

### Square Brief cards show up wide

In **Island → Brief → Sections → Edit**, choose the square layout for the add-on. This applies to every card from that add-on. A square card may still fill the row when it has no neighbor. To check the square layout, add two square cards with different IDs. This setting changes the cards in Brief, not the page that opens when you tap one.

### Finding Island settings

All status bar options (status bar icons, clock, privacy indicator information, battery percentage, Smart Wi-Fi and Data, hide status bar, and island status bar visibility) live in one **Status bar** screen. Open it from the **Status bar** section in Island notifications. The old placement and notification status bar controls are merged there and old links redirect. Camera and microphone access indicators belong to Android SystemUI; Nesland does not write an undocumented visibility flag or promise to hide them. After wake or unlock, Nesland reconciles the current requested status bar masks and the explicitly selected static inset once, while preserving the locked-only option and compatibility pause. If the unchanged shell mask is still visibly ignored, the wake path replays only the positively observed and requested icon flags once while preserving other flags. Android and OEM implementations still determine which controls work. The wake path never repeats the density workaround. Ordinary connectivity events are conflated and skip an already verified blacklist if unchanged; preference changes and wake recovery read current state instead of trusting this cache. Charging-only percentage writes compare the current Android setting first. Fallback network polling runs only while a smart network rule is enabled.

Choose **From wallpaper** in the Island visual settings to use the home wallpaper color supplied by Android, with the system palette as fallback. Fixed palettes override activity and notification bubble accents; original app icons and photos remain recognizable. Enable the separate app icon theming setting to recolor supported app icons. This uses the wallpaper color metadata, not wallpaper images.

**Tools** contains Maps power saving mode, Live updates, Caffeinate, Button remap, Conscious gate, Location reached. Location reached has its own tool switch; turning a tool off hides its related island element from **Sources > Elements** without deleting its saved order or hidden state. Hide **Tools** on the dock with **Settings → Show tools** only changes navigation and never turns active tools off.

The main Island screen groups sources by purpose. Use **Show notifications** under communication sources to turn notifications on or off. Tap its gear for the hub, panel and gestures, notification display settings and OTP options. **Timing** and **Daily overview** have direct entries on the Island tab. In **Daily overview**, the Brief settings appear below its switch when enabled. Turning it off hides the controls without resetting their values. Grouping does not change display priority. Edit priorities to reorder sources or restore hidden ones; saving applies the order and hidden entries. Cancel order changes leaves the saved order unchanged; source switches still apply immediately.

### Consistent notification order and timing

Compact notification icons, the expanded strip and the notification panel use the same visual ordering; groups stay contiguous while expanded. Automatic popup delivery retains its own queue. Opening the notification bubble selects its leading icon. The Timing page groups the brief preview, expanded card, icon retention and per-app durations. With the hub enabled, active icons remain until removed; dynamic sorting uses the stored retention time to pin the latest previewed notification instead. On non-foldable devices landscape visibility is controlled in **Island > Visibility**. **Position and size** keeps geometry settings without duplicating that switch. Foldable orientation profiles retain their own controls. Stored preferences are unchanged.

Enable **Keep notifications open while reading** in Timing → Expanded card to stop the timer only for manually expanded ordinary notifications. Incoming alerts wait while reading; closing the card allows normal delivery to resume. Removal, privacy rules, and OTP behavior are not overridden. Disabled by default for compatibility.

Manual browsing follows the same visible order, including archived hub entries. Long notification text can be scrolled; the Island can only show content supplied by Android and the source app. Explicit edits and anchored changes in a native message window update conversation history without reopening an archived alert; indistinguishable updates without stable metadata cannot always be classified.

The expanded notification strip matches the physical left-to-right order of the compact overlapping icons, including centered cameras and both bubble sides. The compact order is frozen when the user requests expansion, before the asynchronous controller transition. Selecting a visible icon does not scroll a strip that already fits. The entire notification body (text and images) is scrollable, with a scroll indicator and interaction keep-alive; card gestures remain available outside the body. Android conversation bubble handling has a separate settings group with the same persisted modes. Only text supplied by Android is available.

When notifications from the app on screen are hidden by the default or an explicit source-app rule, new eligible arrivals wait until that app is left, but only when removing that restriction alone makes them visible. Still-active notifications then use the current display rules and timing; Android removals cancel waiting alerts. Explicit Hide rules and screen/privacy restrictions do not create deferred alerts. With the queue disabled, the newest eligible waiting alert is delivered.

Notification circles shrink and fade when removed, while the other icons keep their order and move smoothly into the available space. The animation respects the Island motion speed.

## Daily overview and custom elements

Enable the sections you want and change their order. Available live activity types follow enabled sources; unavailable entries are hidden without losing their saved preferences. Select custom element defaults under **Sources > Display > Custom elements**. The Builder can inherit or override capsule and bubble visibility, and shares the runtime preview presentation. It also offers direct vibration tests and drag reordering.

## Local diagnostics

Island > Errors and warnings > Reports and support contains local crash reports and issue reporting. Read, copy, share or clear recent uncaught application exceptions yourself. No automatic upload is performed. Android ANRs and native crashes may not be captured. Actual permission issues link to existing Settings permissions; the health panel does not duplicate that checklist.

### In-place Island Playground mode

Enable the Island and connect its accessibility service. Open **Island > Playground** or follow `nesland://open/shell/island/island_playground_mode` to find the switch. Opening the link leaves the switch unchanged. Search also accepts **Playground mode**. Select a source to see a sample. Try pausing a timer, answering a call or changing the flashlight level. These actions change only the sample. Pairing add-ons and learning from real notifications are unavailable during a session.

The regular editors use a temporary preference view. Only presentation settings reach the renderer. The controller applies visibility and lock rules to sample items and keeps live source updates separate. Backups and automation continue to use persistent settings. Test gestures cannot send Island events. The explicit vibration test in settings remains a device test.

Use Apply changes on the Island tab to review grouped eligible preference differences. Select entire categories or individual changes; applying retains the remaining draft. Turning off the switch offers apply all available changes, choose changes, or discard. Unavailable settings and conflicting edits made outside the session are not saved. Leaving Island settings or backgrounding the app still discards uncommitted changes. Only explicitly selected settings are persisted; simulated activity state, system privileges and trust settings are never transferred. A configuration change that recreates the activity keeps the session. Stopping the overlay also ends it. The controller returns to current live items, preserving a dismissal or an automation hide for unchanged content and any independent edits made during the session. Delayed actions from the old session cannot write into the next one.

## Contextual settings help

Ordinary settings share a concise inline summary and one contextual help or warning entry. Additional explanations and real status messages appear together, with the highest severity first. Source help is centralized in the source label catalog. Specialized actions remain available. Full section help is scrollable and never truncated.

## Appearance categories

Island → Visuals keeps preview controls on the parent screen. Layout and text opens the shared swipe-dismissable settings sheet. Colors, background and blur, outline and light effects, and animations open dedicated hosted detail pages. Advanced pickers open above those pages without stacking category sheets. Animation styles and per-phase controls live directly on the animation page. Configuration keys are unchanged. Search and copied setting links open the owning category and reveal the exact control, including legacy options sheets. No configuration is copied or migrated.

## Position and size categories

Five panels cover position (automatic camera alignment, foldable profiles and offsets), size and spacing (width, camera size and gap), expanded view (scale, carousel, width and offset), expanded shape (roundness and padding), and landscape and edges. Visuals and Position and size use the shared `NeslandSettingsCategoryPanels` index. Keep previews and page-level automatic alignment outside the sheets, and keep shorter settings surfaces inline. The shared category metadata owns search and deep-link routing, including legacy keys.

## Display timing categories

Short preview, expanded view and icon timing use the shared bottom panels; app-specific durations open a hosted detail page so the app picker does not stack on a category sheet. Icon timing follows the existing notification-hub mode and availability. Existing timing preference keys, search and copied links route to their owning categories.

## Overview, visibility, gesture and vibration categories

Daily overview groups header, sections, lists, visuals and behavior. Visibility groups screen and lock, screen modes, and elements and apps; status bar settings keep their direct shortcut. Touch and gestures groups tap/hold, dismissal, horizontal gestures and availability. Vibrations keeps the master switch and system recovery on the parent page, with default, element, control and gesture profiles in their own panels. All use the shared settings category index and existing settings. Larger groups such as header/section customization, tap and hold, horizontal gestures and multi-element vibration profiles use hosted detail pages; simple groups remain swipe-dismissable panels. Source and rule pages retain their original routes and scope.

Master controls appear only on the parent category index. A hosted child page reached through a saved link while its feature is disabled provides a shortcut to the parent rather than repeating the master switch. System vibration availability continues to gate all haptic controls and recovery is available on the parent.

Category rows use an upward chevron for swipe-dismissable bottom sheets and a right chevron for separate hosted pages, with matching localized accessibility labels.


### Precision and battery source visibility

Position and size sliders support tenth-unit steps (0.1 dp or percentage points; factors use equivalent 0.001 units). Tap the displayed number to enter it in its displayed unit, or hold the step buttons for larger steps. Per-screen and orientation profiles retain their values.

In Island > Sources, the Battery and Devices gears own visibility by source state. The phone battery can stay visible always, when charging, when low, when charging or low, or when battery saver is enabled. Alert-only mode removes the persistent icon; brief charging, low/critical or saver alerts are chosen separately and use the shared peek duration. The connected-device battery has always, low and connection alert-only modes. Independent visibility thresholds default to the previous low battery threshold; old boolean choices remain effective until a new explicit mode is saved. Source enablement, lock, owner, presentation, and other existing display rules still apply. The normal Android notifications and Daily overview's independent battery information are not changed. The runtime uses existing battery broadcasts and device callbacks, without new polling.
