# App automation

Nesland uses the same Locale/Tasker plugin but separates two responsibilities:

| Block | Purpose |
| --- | --- |
| Island Action / Island event / Island states and Get information | Publish, update and interact with Island elements and check their runtime state. |
| App Action | Set, toggle a Boolean setting, or read a supported setting. |
| App State | Check whether a supported setting equals or differs from a value. |
| App Event | React to actual setting changes, optionally filtering by setting and new value. |

## Access

Enable App automation in the Integrations tab before configuring an App block. The App credential is separate from the Island and general External Control keys. Disabling App access invalidates previous App configurations; reenable and save each App block again to grant new access. Existing Island profiles are unaffected. Only supported automation app callers can receive plugin configurations. Keep configuration access keys private; do not share exports containing them.

## Host setup

Choose App event in Tasker, MacroDroid or Automate to react to a setting change. Use App state to check its current value. Enable App automation separately in Integrations. Revoking that access leaves Island access intact. For each host, verify a matching change, a nonmatching change and a revoked configuration. Check variable names in the host editor.

## Tasker variables

The block uses its own variable prefix. `%nesland_app_setting` identifies the selected catalog setting; `%nesland_app_value` is the canonical current or new value. App Event additionally returns `%nesland_app_previous`. Variables for configured values are resolved by the automation host; selection and operation are stable identifiers, not arbitrary dynamic preference keys. Existing `%nesland_` Island variables are unchanged.

## Settings and architecture

The clock app setting (`island_time_clock_app`) accepts `system` or the package name of an installed app that handles Android’s Show alarms intent, such as `com.google.android.deskclock`. Writing only changes the preferred destination; it does not create, dismiss or modify alarms. If a restored preference targets an unavailable app, the Island uses Android’s resolver.

Open the categorized setting browser in the editor and select a category card with a meaningful icon, then choose a setting. Cards form a two-column grid when space and font size allow; narrow or enlarged-text layouts use one column. Search covers every category, and results and option-only pages remain full-width lists. Back returns to the previous level before closing the browser. App Action, App State and App Event use the same presentation, and existing saved values and variables remain intact. The catalog describes setting types, valid input and supported values once and uses the existing settings repository or feature owner for reading and writing. A configuration cannot write arbitrary Android preferences, grant system permissions, access credentials or activate unsupported privileged operations. When an automation value is unresolved or invalid, the action must fail rather than silently replace a setting with a default. Device permissions and hardware availability still apply.

### Supported settings

The typed catalog follows the settings registered by the app. It includes Island placement and layout, visual effects, timing, behavior, bubbles, gestures, content/media/notification controls, built-in source display defaults, daily overview parts, global and per-interaction vibration profiles, and selected application-interface preferences. Quick notification group previews (0-5), group-count badge style and position are also configurable through App Action. Settings requiring a security or permission grant, raw private content, arbitrary app/provider identifiers, credential management, destructive or privileged system operations and complex rule/profile collections are intentionally excluded from this contract. The registry is the source of truth for supported options, labels and constraints.

Google Sports exposes `island_google_sports_options_` followed by `score`, `teams`, `status` or `finished` as booleans. Keep at least one detail enabled. Use `duration` with 5, 15, 30 or 60 minutes and `tap` with `expand` or `open`. Team text is included in user-selected backups and excluded from automation. The NFC source switch is available, while its privileged tap behavior is device-local.

App events are driven by actual preference changes while the Nesland process is running. State queries report the current saved setting through the same catalog; an unchanged value does not create another event. Automation must not create self-triggering loops by repeatedly setting values in response to the same event. No polling service is started. Change callbacks are coalesced on the main loop, then read against the effective setting; the last 128 change payloads remain available for up to 60 seconds.

The companion TaskerIslandIntegration app remains targeted at the original Essentials provider SDK; these App blocks are native Nesland features only.

## Verification (2026-12-26)

- Nesland: 672/672 local unit tests (107 suites), Debug APK and instrumentation APK compiled successfully.
- Shared Island Kit Tasker module: 5/5 unit tests.
- Original-host TaskerIslandIntegration compatibility: 450/450 unit tests and Debug APK compiled successfully, with unchanged application sources.
- No unit-test failures, errors or skips. The new synthetic App protocol and Quick panel instrumented tests were compiled, not executed (no supported emulator accelerator or connected Android device). Real Tasker integration and physical performance remain unverified. No public release was built or published.
