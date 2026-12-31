# Services & Permissions Matrix

> For Island, accessibility access hosts the overlay; notification listener access feeds notification/clock/navigation data, and calendar access is required for calendar events. Availability is source/device-dependent. See [Island troubleshooting](ISLAND_FORK.md#troubleshooting).

This document outlines background services and system permission requirements across the Nesland app.

---

## Privileged Permission Matrix

- **`WRITE_SECURE_SETTINGS`**: Granted via ADB (`adb shell pm grant pl.nes0x.nesland android.permission.WRITE_SECURE_SETTINGS`; debug builds use `pl.nes0x.nesland.debug`). Allows modifying system secure settings.
- **`Shizuku` Binder Interface**: Enables executing privileged system API calls without full root access. Nesland grants permissions to its own package name (`context.packageName`), so release and debug builds each grant to themselves.
- **Shizuku after migration from Essentials**: A permission granted to `com.sameerasw.essentials` does not transfer to Nesland. After installing Nesland, start Shizuku and grant `WRITE_SECURE_SETTINGS` (or `BATTERY_STATS`) again from Nesland, or use `grant_perms.sh` with the Nesland package names. The script `grant_perms.sh` uses `pl.nes0x.nesland`.
- **`Root` (`su`)**: Used for direct kernel sysfs writes (e.g. charging current control, SurfaceFlinger adjustments).

---

## Developer Guide

Quick Settings tiles were removed from Nesland. Use the in-app Settings screen and the Island elements page instead.

The normal `com.android.alarm.permission.SET_ALARM` permission is used to open the alarm list in clock apps that require it for `ACTION_SHOW_ALARMS`. Nesland does not set or alter alarms through this permission. Package visibility is scoped to the Show alarms intent for the clock picker.

The NFC permission reads adapter state. The local turn-off option uses the existing Shizuku or Porter session on an unlocked phone. It requests persistent NFC disable through the authorized Android NFC service, using the matching shell/root identity. If the interface is unavailable, the only alternatives are fixed Android NFC shell commands. It checks the actual adapter state, does not retry a denied or uncertain request, and opens system settings if access is missing or the change cannot be confirmed. Holds still open settings. Backup import and automation cannot select the turn-off action. Google Sports only reads accessible Google notifications for the current Android user. It never requests a Google account or fetches results.

For the external control receivers, content provider and their permission and token model, refer to [EXTERNAL_CONTROL.md](EXTERNAL_CONTROL.md).

