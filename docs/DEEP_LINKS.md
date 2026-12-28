# Deep links

Nesland uses its own `nesland://open/...` scheme. No website is required. Links to the former online configuration gallery are not supported.

## Creator

Use search or hold a Creator label and choose Copy link. For example, `nesland://open/shell/builder/creator-pill` opens pill options and `nesland://open/shell/builder/creator-field-text2` targets the second text field. The Island Kit registry derives public field keys from the form schema and resolves them against the same filtered groups used for rendering. No tokens, values, list indices or commands are encoded. A link waits for pending confirmations. An unavailable target leaves the current draft and page unchanged. Back walks up the current option hierarchy and the existing step history. Diagnostics retains its separate route.

## Examples

- `nesland://open/island` - Island settings
- `nesland://open/island-elements` - Sources, Elements view
- `nesland://open/island-behavior/island_source_display_settings` - Sources, Display view
- `nesland://open/island-behavior/island_source_bulk_settings` - bulk source defaults
- `nesland://open/statusbar-icons` - Status bar settings
- `nesland://open/settings` - app settings
- `nesland://open/tab/island` - home
- `nesland://open/tab/settings` - settings

Use a feature slug and optional setting key to open a specific setting, for example `nesland://open/statusbar-icons/hide_clock`. Older setting aliases are resolved locally. Configurations can be imported from files within the app.

Run `DeepLinksTest` to validate the current registry. The exhaustive reference can be regenerated with the explicit `updateDeepLinksDoc=true` test JVM property.
