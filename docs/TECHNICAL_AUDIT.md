# Technical audit

## 1.2.0 pre-release review

The comparison covers 36 commits from the v1.1.0 tag (`0eb9ef0`, code 5) to PR #14 (`f995df8`, code 6). The following corrections apply on top of that revision.

| Area | Regression covered | Remaining device check |
|---|---|---|
| Playground | A reused editor could replay an old clear or write. The review now opens on demand, checks legacy visibility changes and preserves unselected drafts. | Change a setting through automation during a session, apply a subset, then exit and reopen. |
| Teach the Island | A stale editor could replace a changed rule. Package filtering before conflation preserves removals during unrelated bursts. | Test notification replacement, projection changes and locking with private content. |
| Device sources | Duplicate alarm times, unrelated torch dump fields and loss of NFC authorization during verification must fail safely. | Check profiles, clock changes, binder death, camera ownership and vendor fallbacks. |
| Overlay and network | Width reads stop when hidden. Old Wi-Fi results cannot overwrite a new connection. Only sources that use stillness refresh on that transition. | Verify wake, rotation, Wi-Fi changes, frame times and power use on hardware. |
| Update | Revision 102 replaces the stability topic in the seven-topic summary and highlights affected controls again after 101. | Check the upgrade, clear highlights and reopen settings in both primary languages. |

The Java 21 build with Island Kit `e6279b8` passed 1,098 application tests across 186 suites with no skips, including eight new regressions. All 53 tooling tests passed. The locale check covered 41 languages. English and Polish have matching primary keys. Community languages use the English fallback for missing text.

Both debug APKs passed signature, ZIP and 16 KB alignment checks. Their merged manifests retain the Tasker and Locale actions with distinct provider authorities and custom permissions. No emulator or physical device was available. Frame times, battery use, in-place upgrades and interaction with installed automation hosts still require device verification.

## PR #14 earlier review

The review covers all 23 commits from `0eb9ef0` on `main` through `d20ba25` on `feat/learn-island-sources` and the fixes that follow. Earlier build results below apply to earlier work.

| Area | Finding and change | Regression coverage or device check |
|---|---|---|
| Playground isolation | Clearing live lists removed automation hides. Reused item keys could retain gestures. A delayed save could obtain a disk editor after exit. Separate live and sample collections, scope gestures and editors to the session, and restore the current live baseline. | `IslandPresentationCommandTest`, `IslandPlaygroundTest`. Also change a real notification during a sample and watch the automation event log on exit. |
| Source actions | The embedded media duration slider wrote directly to disk. Pairing and learned-source screens could reach external providers or real notifications. The signal sheet could request phone access. Use the draft editor, keep management screens outside test mode and render synthetic network data with the live components. | On device, compare stored options before and after the session. Rotate, background the app and disconnect accessibility in separate runs. |
| Rendering | Some samples duplicated native UI. Timers woke independently of displayed second boundaries and rebuilt unrelated items. Share renderers, update changing items and stop idle clocks. | Check timer pause offsets, calls and gate expiry in `IslandPlaygroundTest`. Compare traces using [the performance guide](PERFORMANCE.md). |
| Network observers | Disabled network features kept callbacks active and could look up VPN details. Observe each feature only while needed and cancel outstanding lookups on stop. | `IslandPlaygroundTest` covers network filters. Toggle Wi-Fi, VPN, signal and Brief independently on a device and check callback counts. |
| Overlay | A healthy drawing root could mask a lost input window. A configuration change could leave recovery exhausted. Reconcile input windows independently and renew bounded recovery on wake or configuration change. | `SharedOverlayRecoveryTest`. Try lock, unlock, rotation and compatibility pause while the second layer remains registered. |
| Alerts and privileged actions | A sports score could inherit an unrelated number range. Learned filters left old content visible during replacement. NFC authorization could change during a read. Recheck action eligibility and device lock for NFC and torch controls. | `GoogleSportsTest`, `NfcDisableControllerTest`. Check live revocation, hardware fallback, replacement notifications and multiple learned rules on a device. |
| Compatibility | Reconnecting could keep the listener for an earlier preferences instance. Bind the current store once and reject callbacks from the old store. | `CompatibilityEventRuntimeTest` verifies manual pause on reconnect and checks that accessibility suspension alone leaves the notification epoch intact. |
| Presets and Tasker | The wallpaper role had no preset validation or Tasker picker subgroup. Use the existing enum for allowed preset values and place the setting beside icon colors. | `SharedSettingSchemaTest`, `TaskerCatalogPickerTest`, `IslandIconColorSelectionTest`. |
| Settings | The Playground switch lacked a search destination. Separate palette observers repeated work and could retain old selections. Use the Island root destination, a shared palette snapshot and revision 92. | `IslandSourceSettingsRouteTest`, `WhatsNewRevisionTest`. Review English, Polish and fallback text on a small screen. |

The patch keeps the persisted settings schema, backup formats, provider identity, Island Kit interfaces and Tasker, MacroDroid and Automate wire values. It adds no new automation permissions.

Local verification used Java 21 and the pinned Island Kit composite at `e6279b8`. All 1,060 application tests passed in 175 suites with no skips, including the three failures reproduced from the previous PR run. `:app:assembleDebug` also passed. Static checks passed, including 53 tooling tests, validation of 41 locales and a reproducible translation catalog. English and Polish are complete. Other locales use English fallback for missing strings.

The English and Polish wording update added search tests for both the current and previous labels. The follow-up debug build passed all 1,062 tests in 176 suites with no skips. The packaged resources contain the new labels in both languages.

No emulator or physical device was available. The device checks in the table remain open, including frame timing, actual window recovery and end-to-end automation with the installed host apps.

## Integration review, 2026-12-27

| Flow | Failure found | Coverage and remaining check |
|---|---|---|
| Builder to saved project | Inactive fields and unfinished rows could be missed when deciding whether to discard edits. Reactivation could reapply the initial document. | Check dirty state against the full editable draft. Confirm replacement after parsing. Exercise tab switching, keyboard input and cancellation on a device. |
| JSON to Tasker to host | Duplicate keys were ambiguous. An empty substituted target could widen a command. Native batch placement and page-independent Brief taps could be lost. | ConfigurationJsonTest, TaskerFieldsTest, BuilderStateTest, PluginProtocolTest and TaskerXmlMigrationTest. Verify exported profiles in Tasker. |
| Storage to publication | Expired rows occupied rolling capacity. A failed parse looked like an empty list. A stale gesture could affect a replacement. | EntryRulesTest, CardEntryStoreTest and BriefInteractionTest. Test process death, clock changes, pause and reconnect with the real services. |
| Display and diagnostics | Switch and pill IDs collided. Preview expiry was capped at the expanded timeout. Diagnostics could report a disabled attachment as visible. | IslandCommandScopeTest, PreviewInteractionTest and CardDiagnosticsEngineTest. Check actual overlay placement, gestures and haptics on hardware. |
| Backup to preferences | Numeric conversion lost precision and replace mode could remove local credentials. | NeslandBackupFilesTest checks exact numbers, duplicate fields and storage types. Input is validated before writes. Separate SharedPreferences files have no common transaction if storage fails. |

The local composite uses the same Island Kit in both apps. The provider keeps the original Essentials identity and rolling limits. Native overview capacity and optional presentation fields are isolated from the provider. The SDK namespace and published component names stay unchanged.

### Phase-end verification, 2026-12-27

| Project | JVM unit tests | Debug build |
|---|---:|---|
| Island Kit (all modules) | 60 / 60 (15 suites) | Passed - `testDebugUnitTest assembleDebug` |
| TaskerIslandIntegration | 467 / 467 (38 suites) | Passed - `:app:testDebugUnitTest :app:assembleDebug` |
| Nesland | 814 / 814 (132 suites) | Passed - `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` |

Python tooling and CI checks also passed: 44 passed and one skipped in Nesland, 41 passed in the companion. The final Nesland retry reused the unit test outputs from the immediately preceding phase-end run. The Android test APK initially failed D8 because four instrumented test method names contained spaces, which are not supported at min SDK 26. The tests now have valid method names and verify the current separated broadcast details and sentence-case labels; the final Debug and Android test APK builds succeeded.

No Android device was attached and the emulator acceleration driver was unavailable. Instrumented tests were compiled and packaged, not executed. The physical checks listed above and the original Essentials/Tasker round trip remain open; the private Performance variant was not built as part of this audit. No commit, push or release was made.

## Review of 2026-12-26

## Scope and compatibility

This audit covers Nesland, TaskerIslandIntegration and the local nesland-island-kit composite build. Changes were made on top of existing uncommitted work, not against a clean historical checkout. The original Essentials repository was not edited. The companion targets the original Essentials provider SDK; Nesland uses its own native integration. Package and component identifiers, provider authority, AIDL and wire field names are unchanged. No release, remote, signing configuration or credentials were changed.

## Findings and implemented changes

| Area | Finding | Resolution |
|---|---|---|
| Notification age | Live extraction used processing time while a later snapshot used Android post time. Reopening could show a different age. | `NotificationPostTime` supplies one source for both. `NotificationAge` calculates the localized age and updates at minute boundaries without changing equal UI state. |
| Notification lifetime | A manual expansion could inherit the remaining preview time or compete with the generic controller timeout. Concurrent touch and reply holds could also interfere. | `PopupMode`, `NotificationDurations`, `PopupTimer` and a cancellable `DelayScheduler` separate preview, automatic-card and manual-card lifetimes. Manual expansion starts the expanded duration, zero means no automatic deadline, OTP retains its own duration, and holding pauses a monotonic timer. The controller checks timer ownership after accepted expansion. |
| Notification transitions | Replacements, deferred entries, reading mode and removal were handled together. | Explicit transitions in `NotificationsPlugin` distinguish these cases and preserve the selected entry while reading. |
| Card commands and event fields | Raw action values and repeated event-field mappings were spread across apps and editors. | Island Kit owns `CardCommand`, `CardEventData`, validation choices and common wire keys. Host-specific commands and event destinations remain in application adapters. |
| Entry lifecycle | Both applications independently implemented merge, ordering, limits, and expiry. | `EntryUpdate`, `EntryRules`, `EntryLifetime` and `BriefTapPolicy` centralize the pure transitions. Existing Brief tap behavior differs intentionally between the native and original Essentials hosts. |
| Native persistence and clear | Restored entries did not always get a new expiry schedule; a type-only clear could retain entries of that type. | Initialize listeners before publication, schedule the next deadline on startup, and match the requested command scope. Legacy explicit keys remain supported. |
| Host callbacks | Delayed work could execute for a replaced Binder connection or entry. | `HostSession`, `IslandBridge` and SDK provider helpers scope queued operations and callbacks to the originating connection and revalidate identity. `TaskerEventBuffer` preserves bounded, non-consuming event correlation within the existing time window. |
| Compose and dependencies | Builder preview orchestration was mixed with the screen, and unrelated or duplicate dependencies remained. | Extract `BuilderPreviewPanel`, keep preview state local, share editor controls through Island Kit, remove duplicate Compose declarations, unused online-help Media3 dependencies and the unused direct SDK Compose dependency in Nesland. |

## Regression coverage

- `NotificationTimingTest`: consistent source age, clock rollback, minute boundaries, OTP precedence, manual expansion during a hold, zero-duration cancellation.
- `NotificationExpansionTest`: instrumented synthetic notification delivery and real controller/plugin transition while touch is held. It does not replace physical-device testing.
- `IslandCommandScopeTest`, `NeslandTaskerProtocolTest`, shared `EntryRulesTest` and `TaskerEventBufferTest`: command scope, wire fields, lifecycle, both Brief policies, correlation and expiry.
- `BriefInteractionTest`, `IslandEntriesTest` and existing companion tests: session replacement, delayed gestures, entry identity and import/export compatibility.
- Nesland novelty batch 2 marks the visible notification timing and Builder/integration changes without invalidating prior acknowledgments.

## Remaining technical debt and recommended order

1. Split the largest remaining Nesland components by ownership, not line count alone: `SettingsRepository` (5,064 lines) into preference areas while preserving keys and migrations; `NotificationListener` (2,448) into extraction, ranking and reconciliation; `NotificationsPlugin` (2,237) into queue, interaction and render projection; and `IslandCoordinator` (1,921) into lifecycle, routing and policy adapters. `IslandSubSettingsUI` (2,435) is also a candidate for focused composable sections. Do not mix these broad refactors with a release without new regression tests.
2. Continue eliminating duplicated validation and wire literals only where a common type exists. Keep serialization compatibility and host-specific policy explicit. Do not introduce interfaces purely to reduce a parameter count; prefer a data object for cohesive inputs and preserve readable composable APIs.
3. Profile actual frame time, allocations and services on Motorola before claiming improved performance. Use realistic notification bursts, grouped updates, rapid gestures, touch holds, replies, timer replacement, process restart, and preview interactions. A successful build does not prove runtime performance or integration delivery.
4. Run original Essentials companion smoke tests with a verified host flavor; confirm a saved Tasker profile, provider connection, capsule, tap callback and expiry. Device behavior and any newer standalone host must be tested separately.

## Verification

All phase-end verification completed against the current local sources on 2026-12-26:

| Project | JVM unit tests | Debug build |
|---|---:|---|
| Island Kit (all five modules) | 40 / 40 (12 suites) | Passed - `testDebugUnitTest assembleDebug` |
| TaskerIslandIntegration | 450 / 450 (37 suites) | Passed - `:app:testDebugUnitTest :app:assembleDebug` |
| Nesland | 654 / 654 (103 suites) | Passed - `:app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` |
| Total | 1,144 / 1,144 | All passed |

All recorded unit suites have zero failures, errors or skips. The Android instrumentation APK, including `NotificationExpansionTest`, compiled successfully but was not run: the local emulator reports no hardware accelerator, and ADB listed no connected Android device. The Motorola and original Essentials host smoke tests remain unverified. No public release was built. After the initial Debug verification, the owner requested a private Performance APK.

The workspace had been relocated. Gradle's incremental DEX transforms still referenced the old directory, so only the stale generated transforms and old configuration cache were backed up, without cleaning source or disabling caches. The final Nesland build resolved three missing transitive dependencies from its configured repositories after an offline attempt. The successful Tasker and Nesland builds took 4m 9s and 13m 3s respectively; the standalone Kit build took 4m 29s. These are build durations, not runtime performance measurements. Existing Android/Compose deprecation and redundant-expression warnings remain technical debt; migrate those APIs in focused, compatibility-tested changes rather than silencing them.

The application debug APKs are in each app's `app/build/outputs/apk/debug/app-debug.apk`. The instrumented Nesland APK is in `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`. No commits, pushes or public releases were made.

## Performance follow-up

`:app:assemblePerformance` succeeded in 14m 5s, including R8, resource shrinking and vital lint. The private 1.0.0 (version code 2) APK is `app/build/Nesland-1.0.0-performance-audit.apk` (11,121,837 bytes, SHA-256 `4A741D325D4427C8212B9DF131F9E764A508B8B5A8B226ADEF0ADA8ADFD51E15`). APK v2 signature verified, with the same debug certificate and package as the preceding private build; no device installation or physical runtime test was performed.
