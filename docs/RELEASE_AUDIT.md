# First public release audit

Local working trees, 2026-12-28. This record covers Nesland 1.0.0 (3), Island Kit 1.0.0 and Tasker Island Integration 1.7.0 (12). The trees include changes that predate the review. Repeat the checks against the approved commits and final signed artifacts.

## Scope and changes

- Compared the launch summary with [Essentials v23.2](https://github.com/sameerasw/essentials/releases/tag/v23.2) and the [reviewed upstream source](https://github.com/sameerasw/essentials/commit/0b053e070a769226f56def2162e6e3c325a14624). The six topics cover guided import, element creation, display rules, built-in automation, compatibility mode and translation. Revision 52 starts with no highlight items. Future releases append batches. Reading the summary and clearing highlights remain separate actions.
- Removed the app blur option, its slider, edge filters and obsolete presets. Scrims cover menus and bar edges. Artwork, Island background, pulse and motion preferences remain separate. Old configuration files may contain retired app keys. They must never override current Island settings.
- Both apps use a shared host list and separate package-targeted plugin requests for Tasker, MacroDroid and Automate. Locale remains part of the protocol and legacy data. The companion retains its original application ID, SDK, grant model and component names. The Android caller package check does not attest a publisher certificate. Secure raw TAPPED delivery and Tasker XML remain Tasker-specific.
- Reviewed manifests, backup exclusions, access and sharing. Restricted FileProvider roots, window navigation and the alarm activity. Stable updates accept known repository URLs and recheck the package, version, production flag and signer on a private copy. Notification requests use WorkManager and require an explicit install action. See [privacy and access](PRIVACY.md).
- Reviewed shared controls, labels, motion and fallback selection. English and Polish are the maintained bases. Community translations are incomplete. See the [coverage table](LOCALIZATION_COVERAGE.md). Resource checks cannot establish idiom, readability or layout.
- Reviewed workflow triggers, source revision checks, distribution names and key handling. Keep signing credentials outside source control. Both consumers pin the reviewed clean Kit 1.0.0 commit. Private staging uses one read-only deploy key per application. Confirm hosted CI against the pinned source before release.

## Local verification

- Island Kit: 85 JVM tests passed; Debug and Release AAR assembly succeeded for all five modules.
- Tasker Island Integration: 475 JVM tests passed; Debug, Performance and unsigned Release assembly succeeded. Performance APK signing and 16 KiB alignment verified; release package unsigned.
- Nesland: the full suite ran 827 scenarios, with 826 passing and one incorrect host-filesystem test. Isolated the public-launch tests from production application startup so a crash handler cannot terminate the JVM. Replaced the Windows-incompatible URI path test with a manifest/resource assertion and added the original URI contract test to Android instrumentation. All five public-launch JVM tests passed on rerun; all 827 distinct JVM scenarios passed across the two runs. Debug, Performance and unsigned Release APKs assembled; Android instrumentation APK compiled after the test adjustment.
- Both Performance APKs use the local debug certificate, are non-debuggable, and match the production package IDs and version codes. Nesland unsigned Release 16 KiB alignment verified.
- Localization validation covers 41 configured locales, with English fallback. Wrapper, source hygiene, release-notes and project checks passed. The pattern-based scan is not a full historical credential or license audit.
- No physical Android tests, signature upgrades, live update download or hosted CI results are claimed by these local checks. The final public signing and publication remain pending owner approval.

## Device acceptance checklist

Use dedicated devices and disposable data. Keep installation keys consistent within each upgrade test. Record model, OS, locale, font scale, build code and certificate. Attach sanitized logs only.

- [ ] Start fresh, skip or complete the tutorial and import an Essentials backup separately. Check the first summary after setup, rotation, dismissal, restart and manual reopening. No development history or old highlights should appear. Restore a backup with retired app blur settings.
- [ ] Exercise compact and expanded Island states, cutouts, rotation, hiding, reattachment, media, artwork, pulse and quick actions. Check touches, haptics, predictive back, dimming and scrolling in light and dark themes. Run [comparable physical traces](PERFORMANCE.md) on the private Performance APK.
- [ ] Mix conversations, groups, ongoing media and live updates. Test order, reply, dismissal, source exclusions, lock-screen privacy and source-app rules. Switch apps, revoke and restore notification access, then confirm no duplicate events, dropped notifications or unexplained resets.
- [ ] Verify manual pause separately. For [compatibility mode](COMPATIBILITY_MODE.md), use a harmless test app on Android 12 or later and authorized Shizuku. Check re-entry, delay, split screen, profile restrictions, an unavailable service and a changed service list. Only Nesland accessibility may be suspended. Unknown state must leave settings untouched.
- [ ] Open existing drafts and profiles. Check preview gestures, invalid data, canceled image selection, step changes, reorder, undo where supported, save, export, import and publication. Confirm that editor actions do not alter the original before save.
- [ ] Test each of the three automation apps against Nesland and the companion separately. For the companion use original Essentials with provider support. Configure, reopen and run actions, events and conditions where supported. Verify token rotation, canceled edits, stale queries, grant revocation and reconnection. Check legacy Tasker profiles, XML and raw callbacks. Reject unknown callers.
- [ ] Test English, Polish, an incomplete translation, RTL and a large font on a short screen. Press the text, icon and padding of supported controls in translator mode. Check that long press edits a label without firing the action. Verify local override reset and fallback to English.
- [ ] Test signed upgrades from all distributed predecessors. Try cancellation, no network, denied notifications, a stopped process and an invalid APK. Only an eligible production upgrade should reach Android's installer. Confirm disabled automatic checks stay off and manual checks remain available.

## Release gate

Follow [the release procedure](RELEASING.md). The device checks, signing, live update path, hosted CI and full dependency and asset license clearance remain open. No remote resource, release or tag is required for the local checks. Keep Debug, Performance and unsigned packages private.

## Release candidate follow-up (2026-12-28)

- Pattern-scanned 161,743 reachable Git objects across the three development repositories. No signing key or recognized live credential pattern was identified; historic local SDK configuration and obsolete namespace references remain in private development history. This scan does not prove that no secret has ever existed. Nesland's public tree excludes the old history and unused restricted clock assets.
- Removed the Google Play services location SDK and preserved location alarms and the travel compass using Android location providers. The generated Debug and Performance dependency inventories contain no com.google.android.gms artifacts. Location requests are bounded and cancel with their owning lifecycle. The full local JVM suite passed 840/840 tests, including five new provider and permission tests. Physical location tests and final signed package verification remain outstanding.
- Google Sans Flex includes its SIL OFL 1.1 notice. The libsu 6.0.0 upstream license is Apache-2.0; the exact TaskerPluginLibrary 0.4.10 Maven source JAR is available. Preserve the GPL and MIT notices and corresponding source, and review the exact Tasker library build sources before binary distribution.
- Public Tasker Island Integration 1.6.0 uses version code 10 and the same certificate fingerprint as its protected release environment. The planned 1.7.0 uses code 12 or higher. Preserve the established package and key.
- The final public README uses seventeen original screenshots supplied by the owner (six full screens per language, a common compact Island and two close-up Island examples per language). PNG metadata was empty and file bytes and links were checked.

Performance with Android location providers built successfully. Additional cutout and translation fixes are under verification. The final signed release, hosted CI for the exact public candidate, and device acceptance remain release gates. Do not publish private development artifacts.
