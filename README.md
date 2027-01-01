# Nesland

**English** · [Polski](README.pl.md)

A customizable Island for Android. See notifications, music, device status and your own elements around the front camera, without leaving the app you're using.

[Download](https://github.com/Nes0x/Nesland/releases) · [Changelog](CHANGELOG.md)

Try settings and sample activities in [**Island → Playground**](docs/ISLAND_FORK.md#in-place-island-playground-mode). Apply all or selected changes before leaving the Island tab or switching apps. Any remaining test changes are discarded.

Customize the Island through focused settings pages and panels in Position and size, Visuals, Daily overview, Visibility, Timing, Touch and gestures, and Vibrations. Preview controls and master switches stay on the parent screen when applicable.

Tap a geometry value to enter it precisely, or hold the step buttons for larger adjustments. Under Island → Sources → Battery or Devices, choose when the battery stays visible and when alerts appear.

## Screenshots

<p align="center">
<a href="screenshots/island-compact.png"><img src="screenshots/island-compact.png" width="420" alt="Compact Island showing time and battery"></a>
</p>

<p align="center">
<a href="screenshots/en-island-overview.png"><img src="screenshots/en-island-overview.png" width="340" alt="Expanded daily overview"></a>
<a href="screenshots/en-island-popup.png"><img src="screenshots/en-island-popup.png" width="340" alt="Custom live stream popup"></a>
</p>

<p align="center">
<a href="screenshots/en-island.png"><img src="screenshots/en-island.png" width="220" alt="Island settings"></a>
<a href="screenshots/en-integrations.png"><img src="screenshots/en-integrations.png" width="220" alt="Integrations"></a>
<a href="screenshots/en-settings.png"><img src="screenshots/en-settings.png" width="220" alt="App settings"></a>
</p>

<details>
<summary>Builder screens</summary>

<p align="center">
<a href="screenshots/en-builder-content.png"><img src="screenshots/en-builder-content.png" width="220" alt="Builder - Content"></a>
<a href="screenshots/en-builder-options.png"><img src="screenshots/en-builder-options.png" width="220" alt="Builder - Options"></a>
<a href="screenshots/en-builder-export.png"><img src="screenshots/en-builder-export.png" width="220" alt="Builder - Export"></a>
</p>

</details>

## What can you do?

- Read, reply to and group notifications straight from the Island.
- In Island → Sources, use the gear next to NFC to choose between opening settings and switching NFC off with authorized access. Filter Google Sports notifications by team, choose match details and set how long final results stay visible. A separate indicator identifies apps exclusive to another active profile.
- Check **Island → Errors and warnings** for actual problems, recovery actions, diagnostic tools, crash reports and issue reporting. See and forget unavailable add-on connections there.
- Open **Island → Sources → Notification tracking** to create a rule from a notification. Preview matching text, choose an icon and decide whether a tap opens the notification.
- Take over an automatic collapse by dragging the Island before it closes.
- Swipe up to close the quick panel. Slide back down before lifting your finger to keep it open.
- Customize what appears, when it appears and how it looks, including five animation families and nine motion profiles, with independent choices for expansion, collapse, appearance and disappearance in one animation settings page. Configure sources even when their Island switches are off. Sources for disabled tools stay hidden until those tools are enabled.
- See which settings changed after an update, or switch off the highlights in Settings.
- See a daily overview, media controls, timers and device information, with smooth clock and timer digits.
- Use timer controls from your clock notification and follow downloads and installations when apps share their progress with Android.
- Create Island elements without writing code. Choose image sizes independently for expanded views and overview cards, and test them in a preview that runs independently of live playback.
- Automate the Island and app settings with Tasker, MacroDroid, Automate or the [external API](docs/EXTERNAL_CONTROL.md).
- Choose icon colors from content, your home wallpaper and system palette roles, or a fixed color. App icon theming is optional.
- Choose Celsius, Fahrenheit or the system temperature unit in Settings.
- Choose the clock app opened by the Island time and daily overview in the clock source options.
- Choose from 41 languages. In translation mode, hold a control to edit its label on your device. Submit changes through [one pull request](https://github.com/Nes0x/nesland-island-kit/tree/main/translations/contributions).
- Import compatible settings from Essentials.
- If Android misses your alarm, try **Island → Errors and warnings → Check next alarm**. With authorized Shizuku or Porter access, Nesland can recover verified alarms from your profile.
- On compatible devices, observe flashlight state through authorized Shizuku when direct camera observation is unavailable. Choose a flashlight tap action, including direct turn-off when safe, an explicitly confirmed experimental Shizuku off action, or opening Quick Settings.
- Use arrival alarms and the travel compass with Android location providers, including on phones without Google Play services.

## Get started

1. Install Nesland on Android 8 or later.
2. Follow the optional tutorial or import your Essentials settings.
3. Explore the Welcome to Nesland guide, then enable the Island, grant the permissions you need and make it your own.

External Island add-ons must explicitly support Nesland. Discovery alone does not confirm compatibility. See [provider compatibility](docs/ISLAND_PROVIDERS.md#security-model).

Some advanced features need additional permissions or Shizuku. Compatibility mode can pause Nesland in selected apps, but cannot guarantee access to them.

## Migrating from Tasker Island Integration

Already using Tasker Island Integration? Export your existing Tasker profile, task or project as XML. In Nesland, go to **Settings → Backup → Load configuration → From Tasker Island Integration**, select the export and review the converted copy before importing it back into Tasker. Supported Island actions and profiles are converted; unsupported blocks remain unchanged.

<details>
<summary>Where to find migration</summary>

<p align="center"><a href="https://github.com/Nes0x/TaskerIslandIntegration/blob/417ad72828843ad9a71d647edc6114a0f609e36d/screenshots/en-tasker-migration.png"><img src="https://raw.githubusercontent.com/Nes0x/TaskerIslandIntegration/417ad72828843ad9a71d647edc6114a0f609e36d/screenshots/en-tasker-migration.png" width="420" alt="Nesland Load configuration menu with Tasker Island Integration import"></a></p>

</details>

## More information

- [Documentation](docs/README.md)
- [Privacy and permissions](docs/PRIVACY.md)
- [Build from source](docs/RELEASING.md) and [licenses](THIRD_PARTY_NOTICES.md)
- [Report an issue](https://github.com/Nes0x/Nesland/issues)

Nesland is an independent project based on [Essentials v23.2 by Sameera Sandakelum](https://github.com/sameerasw/essentials/tree/v23.2) and its [contributors](https://github.com/sameerasw/essentials/graphs/contributors). It is not affiliated with Essentials; please report Nesland issues in this repository. Nesland uses the shared [Island Kit](https://github.com/Nes0x/nesland-island-kit). If you use original Essentials instead, install [Tasker Island Integration](https://github.com/Nes0x/TaskerIslandIntegration) for its automation support.
