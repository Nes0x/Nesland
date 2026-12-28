# Privacy and access

Review the Android prompts for each feature. Disable access in Android settings when you stop using it. See [the service inventory](SERVICES_AND_PERMISSIONS.md) for implementation details.

| Access | Purpose and handling |
| --- | --- |
| Notification access and media sessions | Render notifications, media and actions. Content may include sensitive messages. Check lock-screen and app exclusions before enabling previews. |
| Accessibility, overlay, usage and app visibility | Render the Island, detect foreground changes and select apps for rules. Android and device vendors control service lifetime. Compatibility mode cannot guarantee acceptance by another app. |
| Shizuku and privileged settings | Optional advanced controls and separately enabled recovery of Nesland accessibility. Review [the recovery limits](COMPATIBILITY_MODE.md). |
| Location, network and Bluetooth | Location alarms, travel tools and device status. Location tools request a current position from an enabled Android location provider. Optional network features contact the chosen services. Starlink access uses a local cleartext exception for 192.168.100.1. |
| Calendar, contacts, phone and audio | Optional overview, caller information, call actions and media controls. |
| Internet and installing updates | Automatic and manual checks contact GitHub. Notification downloads run via WorkManager. Android DownloadManager stages the file. The installer receives a read grant to a private cache copy after package, version and signer checks. Android asks before installing an update. |
| Plugins and exports | A saved automation can contain a credential. Treat automation exports as private. Keep token-free access off. Review files before sharing them. |

Android backup is disabled. User-selected exports, optional scheduled backups and explicitly shared crash reports are separate. A backup can contain personal preferences. The app excludes local credentials and compatibility settings from portable configuration. Local translation overrides stay in the app until exported. Crash reports are stored locally. Redact identifying details before sharing. Third-party sites opened in web previews have their own data practices. Private mode cannot guarantee isolation from other sessions.
