# Island automation API

Nesland exposes Island action, Get information and Island event through one Locale/Tasker plugin. Tasker, MacroDroid and Automate can configure its actions and queries. The plugin handles its own access key. Do not publish configurations containing that key. For application-wide settings, use the separate [App automation blocks](APP_AUTOMATION.md).

## Island event

The public Android broadcast action is `pl.nes0x.nesland.action.ISLAND_EVENT`. It applies to custom Island elements (pill, line, brief card, option and audio attachment), not just cards. Tasker, MacroDroid and Automate can request filtered events through the plugin. In MacroDroid, select the Tasker/Locale Plugin trigger. In Automate, select the Plug-in event block.

| Field | Description |
| --- | --- |
| `kind` | Element type |
| `key` | Element identifier |
| `gesture` | Interaction or event |
| `id` | Control or action identifier, if present |
| `value` | Returned value, if present |
| `data` | Additional returned data, if present |

In Tasker the output variables use the `%nesland_` prefix, for example `%nesland_value`. Keep the same element identifier when updating an existing element.

Native items and overview pages accept `nesland_expanded_image_size`. Overview cards independently accept `nesland_brief_image_size`. The values are `standard`, `large` and `extra_large`. Existing drafts retain their sizes. For a merge, omit a field to retain its current value or send `standard` to reset it. These choices also work in batch entries and Tasker variables. Square cards keep their footprint. Wide custom surfaces use 64, 128 or 192 dp.

The separate TaskerIslandIntegration provider SDK remains supported. Its provider discovery, AIDL and wire contract have not changed. The previous Nesland-specific raw command provider and broadcast API are not part of this current contract.

The plugin keeps the last 32 event payloads for up to 60 seconds. Multiple profiles may read the same event. The broadcast fields and variable prefix stay the same.

The clear command removes entries of the selected kind, or all kinds when none is specified. A legacy explicit key still limits the operation. Use remove for one specific entry. Saved deadlines are restored when the Island starts.

New version 1 Tasker configurations record dynamic command targets separately. A variable that becomes blank in `action`, `kind` or `key` cannot widen the command scope. Legacy bundles remain readable. An old action already resolved to an empty field has no such provenance. Re-save it to enable this guard. Empty text remains valid.

The pair of kind and key identifies a stored entry. A switch and a pill may use the same key. The host gives them separate internal IDs and reports the original key in callbacks. Overdue entries are processed before same-key updates. Paused integrations suppress callbacks for deadlines that passed while paused. An explicit clear can reset an unreadable list. A selective update cannot overwrite it.

## Native Island presentation actions

Island action separates the existing Creator and commands for custom elements from built-in presentation actions. Previously saved custom actions and the clear/remove commands remain unchanged. New native actions use explicit wire values and a required native_source target:

| Action | Meaning |
| --- | --- |
| native_hide | Temporarily hide current matching elements from the Island. |
| native_restore | Restore matching elements hidden by this command, subject to normal display policy. |
| native_expand | Expand an eligible element of a specific built-in source if its expanded view exists. |
| native_collapse | Collapse the current matching expanded view or preview. |
| native_peek | Show a specific source preview if it supports one; peek_ms is 1000-10000, default 3000. |

Choose a supported source in the plugin, builtin_all (all built-in sources) or island_all (built-in and own elements, excluding separate third-party provider surfaces). All-target commands are only available for hide, restore and collapse. These are transient presentation controls, not source deletion: notifications in Android, media playback, timers, saved custom elements and settings remain unchanged. New or replaced elements may appear normally. The live Island must be enabled and unlocked, with no preview overlay; unsupported or unavailable views return an error instead of bypassing normal display policy. Only the authenticated native plugin path accepts these commands.

## Native Island and built-in element events

Choose a category explicitly under Built-in elements in Island event. The original custom-element filters and saved wildcard profiles keep their original meaning; native events use a separate correlation buffer and do not evict pending custom events. Supported native events have `kind=island_lifecycle`:

| `gesture` | Meaning |
| --- | --- |
| `island_expanded` | The real Island moved into expanded view. |
| `island_collapsed` | The real Island left expanded view. |
| `island_shown` / `island_hidden` | The real Island becomes visible or hidden. |
| `builtin_tap` / `builtin_long_press` | Shared Island touch or hold on a built-in source. |
| `builtin_open_requested` | An explicit source open request, not confirmation of app launch. |
| `builtin_dismiss_requested` / `builtin_advance` | Accepted dismissal request or queue advancement. |
| `builtin_shown` / `builtin_hidden` | The first/last displayed element of a source appears/disappears. |
| `builtin_expanded` / `builtin_collapsed` | The focused expanded source changes as a view opens, closes or switches. |
| `notification_arrived` | A new eligible notification arrived via the real live notification path while unlocked; snapshots and edits do not count. |
| `source_started` | The first displayed item for an allowed activity source became available. |
| `source_stopped` | The last displayed item for an allowed activity source disappeared. |

For source start/stop events, select an optional activity filter (`call`, `timer`, `progress`, `media`, `navigation`, `travel`, `caffeinate`, `flashlight`, `hotspot`); `key` contains the stable source ID. Other source events can be filtered by the built-in source category. Select builtin_any for all supported native events, or filter by a source; it includes the existing Island/notification/activity events, never custom events. Source events report presentation and availability, including settings-driven changes, not confirmation that an underlying external activity completed. Shared Island interactions are observed, not arbitrary content buttons in another app. The other fields are empty. Notification text, package name, notification IDs, and other private details are not emitted. Lifecycle events are available through the native plugin, not the existing public custom-item broadcast. State baselines and preview/suppressed/locked states do not manufacture events.

## Native presentation defaults

Own elements can inherit their source's default capsule and bubble placement, or use explicit on/off values (nesland_capsule and nesland_bubble: inherit, on, off). Global capsule/bubble switches gate these choices. Builder preview and runtime use the same resolver for native elements. These optional Nesland settings do not rename the external provider SDK fields. The Builder uses the same switch-row style for both fields. Native event help and examples use the %nesland_ Tasker result variables, including data, id and value. The adjacent menu supports source inheritance, explicit on/off, and a variable; partial updates can keep the current value. An inherited switch reflects its source default before global gates. Variables can resolve to inherit/on/off, default, true/false or 1/0; unresolved preview variables inherit the source default, while runtime validation requires a supported resolved value. New native item drafts and newly added batch items explicitly disable the line by default; existing configurations and intentional line templates preserve their settings.
