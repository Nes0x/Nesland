# Feature screens

Nesland exposes the following groups. Use FeatureRegistry, AppSettingsRegistry, NeslandShell and the current screen implementation as the source of truth for visibility and search.

| Screen | Features |
| --- | --- |
| Island | Position, appearance, built-in elements, Daily overview, bubbles and add-ons, visibility, timing, touch and gestures, vibration, display rules |
| Builder | Content, Options, Export; local elements, templates, preview, diagnostics, direct vibration tests and drag reordering |
| Integrations | One Locale/Tasker plugin, supported apps, setup guide, access and external control |
| Tools (optional dock tab) | Live updates, keep screen awake, button actions, app-opening delay, Maps power saving and location reached |
| Settings | Help and guides, local crash reports, language and appearance, visuals and performance, updates, permissions, advanced settings, backup and About |

Feature-specific settings are implemented under ui/features/, chiefly display, hardware, liveupdates, location, power, consciousgate, mediachip, permissions and system. Internal or legacy implementation files are not necessarily exposed to users. Reuse shared unbacked accent row icons in settings and the settings explanation policy in [Development guide](DEVELOPMENT_GUIDE.md#settings-messages).
