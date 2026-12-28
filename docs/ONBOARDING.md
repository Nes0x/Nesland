# First run and Essentials migration

The first-run screen offers two paths: import from Essentials or start fresh. The fresh path offers an interactive, skippable tutorial; the same tutorial is available from Settings > Help without resetting existing settings.

## Release summary

On completion, the first-run flow opens the same sheet as Settings. Reading it and clearing feature highlights have independent counters in private storage. Replaying a tutorial must never mark notes read. Public revision 52 contains six notes and no setting markers. Revisions 1 through 51 and legacy fork versions are absent. An APK code change alone never repeats a summary.

Append a higher revision for every future batch. Reference actual leaf controls and parent routes. Provide localized title and body IDs. Keep the summary short. The settings shortcut reads the latest notes and the automatic sheet deduplicates unread titles in reverse revision order. Test a new installation, an acknowledged upgrade and a repeated launch.

## Migration

1. In the original Essentials, export settings using Settings > Backup. An original feature configuration export is also supported.
2. In Nesland, select Import from Essentials on first launch or from Settings > Backup > Load configuration > Import from Essentials.
3. Choose the JSON file with Android's document picker. Select the compatible sections and confirm. Only selected, recognized settings are replaced; the current configuration otherwise remains intact.
4. Check the Island layout and permissions, especially device-specific placement if selected. You can continue to the tutorial after a first-run import.

Nesland supports the original typed full backup object containing `essentials_prefs` and the schema-1 feature config format. It shares the existing configuration schema and validates exact preference types, bounds, enum values, known icon keys and section membership. Only supported Island, Duo (where compatible) and status-bar icon settings are imported, not every preference in an Essentials backup. Device-specific settings are opt-in. Other preference files, credentials, accounts, provider trust, permission and service activation flags, unknown and incompatible fields are excluded. Data is read only from the selected content URI; Android's app sandbox is not bypassed.

The installed Essentials package, enabled accessibility services and notification access are checked locally on entry/resume. A warning explains potential overlapping overlays, gestures and notification previews. No app is disabled, uninstalled or granted permissions automatically. Existing compatibility is not evidence that both Island overlays should be active at once.

## Ready-made and personal configurations

Settings > Backup offers three presets: Minimal (time, battery and notifications, with a request to hide supported status bar icons), Daily (adds common activities and overview), and Active (additional connectivity and travel content). Android and already-granted privileges determine which system icons can actually be hidden; camera and microphone privacy indicators remain Android-managed. A built-in preset changes only its declared preferences after explicit confirmation and preserves custom elements and rules.

Use Save configuration in Settings > Backup to choose either a full backup or selected settings. The latter is a named configuration of supported saved sections and excludes credentials, permissions and service activation flags; unsaved defaults are not captured. Use Load configuration for both formats and native feature exports, with one file picker and a preview/confirmation appropriate to the detected format. The existing automatic backup list is retained when available. Full restore preserves the original merge/replace semantics with explicit confirmation; malformed/empty full files are rejected before writes. The older raw full formats of Essentials and Nesland are structurally similar, so choose the origin explicitly. Imported Essentials values use the compatibility allowlist rather than full restore. First-run migration remains available.

## Tutorial

An optional first step offers the same built-in configurations as Settings > Backup. Choosing a preset displays the affected settings and requires explicit confirmation; skipping preserves the current setup, including after migration or during replay. The remaining five steps visually demonstrate the dock, notification access bar, Island elements and daily overview, notifications, and Builder/automation. Each has a short instruction, segmented progress, a themed presentation stage and finite animated transitions that respect reduced visual cost and system animation settings. The dock example reveals meaningful destinations rather than placeholder shapes; the access gesture shows a readable sample panel and can be replayed. The Island examples expose explicit local expand, preview and overview controls alongside real touch gestures. A simulated incoming notification exercises the runtime line/expanded state; a Creator draft has a live adjustable temperature and optional line, without saving or exporting anything. If current settings have disabled all demonstrated elements, a clearly labelled local sample can be tried without changing preferences. Optional customization expands only on request; the shared bottom Floating Dock holds Skip step, Next and Finish. The Island examples mount the same `IslandRoot`, `IslandController` and runtime layout-spec factory as the overlay. They use synthetic content with the real compact/line, daily overview header, media, notification and native element components. A local viewport preserves the configured appearance and dimensions where possible, caps the size to fit the tutorial and omits overlay-only backdrop blur. Tap, expand, collapse, peek, overview and configured display timing use the isolated controller. No live notification, media or provider data is read, and system actions or automation events are never sent. The local sample does not open other apps or perform privileged gestures. The tutorial is not a separate drawing of the Island and does not start a service or mutate real Island state. Compact measurements and side limits are isolated from the real overlay, including during collapse previews. Explicit controls change the same preferences as the corresponding settings screens. Each step can be skipped. The system Back gesture/button and the header arrow move to the preceding step through the same saveable state. Back at the first step returns to the initial welcome page or closes a replay; it does not complete onboarding. Finishing or explicitly skipping the initial tutorial completes onboarding. Replaying it does not reset onboarding or the underlying app state.

## Regression checklist

- Fresh install: both entry paths, skip, finish and Back; both languages, narrow screens and large fonts.
- Existing setup: replay and import from Settings without resetting drafts or onboarding.
- Valid original full backup and feature export: preview counts, deselect sections, confirm selective writes, reject malformed/oversized content, skip private/unsupported values.
- Installed Essentials with and without granted services: correct coexistence warning, no changes to the other app.
- Native text-only, icon-only and invalid-image elements: no phantom capsule or activity bubble; legitimate dots and line/expanded content remain.
- Travel tracking: active/paused travel remains visible when enabled; clearing the active trip or disabling its tool removes the source.

Unit tests exercise migration validation, tutorial step/zone logic, native compact publication and travel dependencies. A device check is still required for the exact physical dot trigger and actual overlay behavior.