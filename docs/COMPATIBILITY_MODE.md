# Compatibility mode

## Service-only design

Automatic policy is independent of Island presentation, notification storage, media, providers and Tasker sources. An app transition requests an own-accessibility suspension session. Ordinary app switches never toggle the global manual-pause gate or restart producers. The regular window observer no longer reads additional roots or displays for compatibility.

Select apps under Settings > Compatibility mode. Newly selected apps opt into suspension; older overlay-only selections remain inactive until explicitly enabled. Manual pause remains an independent user action. The owner can also disable just the own accessibility service manually and re-enable it in Android settings.

## Session and recovery

- A normal app window event identifies a selected package and deduplicates repeat events within that visit. The independent recovery service validates task visibility and prerequisites off the accessibility callback thread. No service is disabled on an unknown task state.
- With authorized Shizuku, Android 12 or later, main user profile and the existing explicit policy, request disableSelf on this app's own currently bound service. Persist only the own-disable marker. Android removes its accessibility overlay during unbind. Notification access and other sources remain independent.
- Observe task-stack changes without polling and verify own service removal. On a confirmed exit, wait the chosen delay, recheck the session, task visibility and enabled-service list, then attempt one own-only restoration. No restore on unknown state, reentry, manual cancellation or process death.
- Never change third-party services, global accessibility flags, debugging settings or another app's security controls. Recovery alongside other services requires the separate explicit opt-in and live-list conflict guard; Android has no atomic compare-and-set for this setting. On failure or conflict, remain off and ask the owner to enable the service in Android settings.

The automatic feature is reactive rather than a guarantee that another app accepts the device. It cannot change that app's security checks. Test with harmless selected apps first. No additional permission is granted.

## Verification

- Repeated normal foreground changes must not clear notifications or restart Island sources.
- Enter a selected ordinary app and verify that only Nesland's accessibility service disconnects. Switch away and verify reconnection after the selected delay.
- Exercise reentry during delay, split-screen, lock/unlock, cancellation, Shizuku loss, and concurrent enable/disable of another service. An uncertain result must not trigger a write.
- Exercise manual pause separately. Check preservation of existing notifications and app configuration.
- Unit tests and build verify policy and wiring; physical device traces are required to confirm timing and absence of freezes.
