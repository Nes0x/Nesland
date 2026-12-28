# Island interactions: events, gestures, actions and filters

This reference covers how Nesland cards report events to automation apps and how a gesture chooses one or more actions. The shared vocabulary lives in `pl.nes0x.islandkit.cards.configuration.CardInteraction` in the Island Kit. The kit stays additive: `Gesture`, `Gestures` and legacy action tokens remain valid for `TaskerIslandIntegration`, Essential's Island SDK and saved user profiles.

## Separate concepts

| Concept | Meaning | Where it is configured |
| --- | --- | --- |
| Event | Something a saved card reports to automations, with a stable wire name. | Card field that raises it, or a control such as a button or switch. |
| Gesture | A direct user input on the Island (tap, long press, background tap, expanded tap, swipe dismiss, timeout, expiry). | Builder gesture fields and the Island gesture settings. |
| Action | A step executed when an event fires (send event, collapse, expand, peek, keep open longer, remove, clear, open app). | Action sequence editor on the event field. |
| Filter | Optional constraints on which event a plugin event block reacts to (event, kind, key, identifier). | Plugin event form and card event broadcast. |

Each event lists the entry kinds that can raise it. The form hides kinds and identifiers that do not apply to the selected event.

| Event wire | Builder field | Kinds | Category |
| --- | --- | --- | --- |
| `tap` | `tap` / `brief_tap` | item, brief | gesture |
| `card_tap` | `card_tap` (Brief SDK field) | brief | gesture |
| `long` | `long_press` | item | gesture |
| `expanded_tap` | `expanded_tap` | item, brief, attach | gesture |
| `button` | button list component | item, brief, attach | gesture |
| `page` | `on_page` | item, brief, attach | gesture |
| `input` | `input_action` | item, brief, attach | gesture |
| `option` | switch tap | option | gesture |
| `open` | `on_open` | item | lifecycle |
| `shown` / `hidden` | `on_shown` / `on_hidden` | item, brief, attach | lifecycle |
| `dismiss` | `on_dismiss` | item | lifecycle |
| `timeout` | `on_timeout` | item | lifecycle |
| `expire` | `on_expire` | all | lifecycle |

## Action sequence

Actions run from top to bottom. The editor shows one row per step with a Change order action (drag to reorder) and remove. Only actions valid for the selected card kind and field are offered. A variable value (`%actions`) stays editable as text and is resolved by the automation app before the card is published.

Canonical actions: `callback`, `collapse`, `expand`, `expand:<key>`, `peek`, `keep_alive`, `remove`, `clear`, `open_app`, plus control tokens `ignore` and `default`.

Legacy aliases are still accepted and executed: `tasker` maps to `callback`, `none` maps to `ignore`, and `dismiss` maps to `collapse`. Both `collapse` and `dismiss` close the same view in Nesland, so the builder offers only `collapse`. Opening an app (`open_app` or legacy `open`) becomes `callback` when the "Allow actions that open Nesland" switch is off.

Order is preserved. For example `callback+collapse` sends the event and then collapses the view without opening the Brief page. A Brief tap with only `callback` still opens its page after sending the event. An explicit `ignore` swallows the gesture without running the host default.

Page-off rules differ by owner. The shared kit keeps the TaskerIslandIntegration policy: `page=false` clears page-bound fields including `brief_tap`, so the builder and validation hide or drop it. Nesland's `CardEntries` keeps `brief_tap` and custom card content without a page, because Nesland cards can run a tap action on a page-less compact card. The builder UI still uses the shared policy, so `page=false` hides page-bound gesture fields there.

## Execution

`CardGesture.plan` in the Island Kit turns one gesture and its action list into an ordered step list plus three decisions: consume the gesture, keep the host default, and open the Brief page after tap. Nesland's item mapper, Brief mapper and in-process host adapter all use that single plan. The legacy `Gestures.tokens` function is unchanged for the shared Tasker plugin and Essentials hosts.

Card commands also use one closing action: `collapse`. The legacy command wire `dismiss` maps to `collapse` in Nesland. The shared builder command mode keeps `dismiss` because Essentials maps it to its separate `DISMISS` SDK action.

## Automation apps

The built-in Tasker/Locale plugin targets three supported hosts. The shared Kit records the package list. Actual output handling depends on the installed host version.

| Host | Actions | Conditions | Queries | Plugin events | Event filters | Plugin variables |
| --- | --- | --- | --- | --- | --- | --- |
| Tasker | yes | yes | yes | yes | yes | yes |
| MacroDroid | yes | yes | yes | yes | yes | yes |
| Automate | yes | yes | yes | yes | yes | yes |

Installed hosts are detected with `PackageManager` (the manifest declares the host packages in `<queries>`). The setup dialog shows which apps are installed and what each app can do.

The table describes what Nesland offers through the plugin. Tasker, MacroDroid and Automate receive package-specific requests for Island and App events and state refreshes. An event request carries a lookup key. The host must return the key and an authorized configuration to read matching values. Each host controls how it exposes returned variables. Check actual delivery on the target device.

Custom element events also use the public Android broadcast action `pl.nes0x.nesland.action.ISLAND_EVENT` with extras `kind`, `key`, `gesture`, `id`, `value` and `data`. The action name is available under Integrations > Advanced. Island lifecycle and App events stay within the plugin.

## Island interactions and haptics

All Island items use the same interaction path: `IslandController` handles taps, long press, dismiss and expansion, and `IslandRoot` handles the visual feedback. Compact gestures use one shared runtime (`CompactGestureRuntime`) for horizontal intent, slide feedback, commit thresholds and threshold haptics, so the hidden gesture window and the in-island gesture detector behave the same.

All Island haptics go through `IslandHaptics`, which maps every call to a logical `IslandHapticCue`, a target and an optional card/element override, then routes it through `IslandHapticRouter` to the shared settings-aware engine. Settings live in **Island → Vibration**: a global switch, a default type/intensity profile, and independent overrides for pills, lines, cards, buttons, switches, notifications, gestures, holding, gesture thresholds, and expand/collapse. Global off always wins over every override and test preview.

## Builder previews

The Builder previews use the real Island components: `CompactTemplate` and `LineTemplate` for pills and lines, the Brief card group for cards and `CardSurfaceView` for expanded views. Each preview has a left-aligned label above it: Pill, Line, Card or Expanded view. The collapsed panel shows the real element as a miniature scaled from the same component, and the floating preview panel stays pinned under the step tabs.

Nesland uses Element (Polish: Element) for custom Island content. Daily overview (Brief internally) is the surface where overview elements appear. Existing kit class and SDK field names are unchanged.

### Card vibration fields

Card configuration accepts optional fields with the wire values `default`, `off`, or `type:intensity` (for example `strong:70`). Missing fields mean `default`. Types are `default`, `subtle`, `tick`, `click`, `double`, `strong`, `rumble`; intensity is 10–100.

| Field | Applies to | Controls |
| --- | --- | --- |
| `haptic_pill` | item | Compact pill/item tap and rejected tap |
| `haptic_line` | item | Line tap and line queue |
| `haptic_card` | brief | Brief card tap |
| `haptic_long` | item, brief, attach | Long press on the element |
| `haptic_background` | item, brief, attach | Expanded background tap |
| `haptic_button` | item, brief, attach | Default profile for buttons on the card |
| `haptic_switch` | option | Toggle of the switch card |
| `exp_buttons[].haptic` | item, brief, attach | One button's own override; wins over `haptic_button` and falls back to it when blank or `default` |

Resolution runs global switch → default profile → target → card field → button field. Card fields are additive: TaskerIslandIntegration and Island SDK profiles that do not contain them behave exactly as before. The Builder shows the haptics section only when the host enables `BuilderState.hapticsEnabled`; Nesland enables it, TaskerIslandIntegration keeps its existing UI.

## Interactive Builder preview

The visual gallery shows all available views. Tap or hold the pill, tap the line or overview element, operate buttons, switch values, enter text and move between pages to simulate actions. Test lifecycle events from the Events menu, including shown, hidden, open, timeout, dismiss and expiry when applicable. Restart resets only the local simulation. Gesture plans use the same shared action vocabulary as the native host.

By default the preview never sends external events or mutates stored elements. The Send Island events switch is transient and off initially. Explicitly enabling it dispatches configured callback steps through the same Island event broadcast and Tasker plugin event, carrying kind, key, gesture, id, value and data. Connected automations may run. Other action effects are simulated locally; the preview does not open apps or remove real elements. Unresolved variables remain preview values. Use the separate live test action to publish a real element.

The native gesture editor shows selected actions in individual visual blocks; Add action opens a choice menu. Reorder via the shared drag editor, or edit the raw action list/variable. Detailed instructions remain accessible through help.