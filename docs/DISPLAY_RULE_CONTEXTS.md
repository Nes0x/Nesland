# Display rules: source-app contexts

A single display rule can describe the usual presentation and an optional different view while the app providing the item is open. The rule's source, content, screen and foreground conditions are shared. There is no need to duplicate a rule just to change its behavior inside its source app.

In **How**, choose the usual view, then open **In the source app**.

- Inherit leaves the owner-app decision to the next matching rule and global defaults.
- Show usual view keeps the usual presentation while bypassing the default owner-app hiding.
- Hide retains the existing owner-app hiding behavior.
- Choosing another visible view (standard, expanded, line or icons) applies it inside the source app and overrides global owner-app hiding if that presentation wins the existing priority order.

The base presentation still applies outside the app, or when the current/source application is unknown. A rule can hide an item normally while explicitly showing it inside the source app. Existing landscape and full-screen exceptions are shared by both contexts. Explicit higher-priority restrictions, lockscreen and privacy gates are never bypassed.

Notification grouping, app icon thresholds, arrival pulse, quick-panel layout and carousel layout can also be adjusted independently for the source-app context. Each inherited option first uses the same rule's ordinary value, then lower-priority matching rules, then the global defaults. The rule checker can switch between the source app and another app and evaluates the same policy as the live Island.

## Reading the result

The list describes one rule. An outside-only condition omits source-app overrides. An inside-only condition shows the combined choices once, including individual fields inherited from the usual options. When both contexts apply, a separate line lists only the source-app overrides. Identical panel and list layouts share one label. A hidden view omits presentation details that cannot appear. Use the checker to see the result across matching rules and defaults.

## Saved rules

Legacy presentation, SHOW_OWNER, HIDE_OWNER, INHERIT_VIEW, grouping and VIEW flags are unchanged. Optional additive flags:

- `OWNER_VIEW:<Presentation>`: explicit presentation inside the source app.
- `OWNER_GROUP:<NotificationGrouping>`: a non-inherited grouping choice.
- `OWNER_OPTIONS:<VIEW...>`: the existing typed notification-option encoding for this context.

The parser rejects duplicate/unknown view flags and conflicting legacy owner visibility flags paired with an explicit owner view. Grouping and options require a notification-compatible rule target. The original source-app condition, text/category/channel and provider targeting are unchanged. A source-app-context view makes a live-update rule contextual, so it cannot change the native notification shade permanently.

The rule list summarizes what each rule targets, when it applies and how it changes presentation. The three-step editor retains one draft; additional filters and owner-app options are disclosed on demand. The read-only checker does not write settings.
