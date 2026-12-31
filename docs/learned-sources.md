# Teach the Island and track notifications

Open Island > Sources > Learned sources and tracking or the settings of Google Sports, navigation, timers or live updates.

1. Choose New tracking rule to track a custom notification, or select a built-in source to teach it. Suggested active notifications appear first, with other readable notifications below. Search by app or text.
2. Select a notification. Its app, channel and category define the match. Add an optional case-insensitive text filter or require an ongoing activity. A notification from an incompatible package or a message/call in a specialized source is instead tracked as a custom notification.
3. Choose displayed text, an optional rule name and advanced extraction. Preview actual matching content. RE2 expressions support {0} for the first full match and {1}, {2}, etc. for captures. For example, `([0-9]+) s` and `Remaining {1} s`. No match means no item.
4. Save, edit, pause or delete each rule in the same list. Existing rules can be edited without an active example; a new rule is checked against a live notification before saving.

Only readable active notifications in the current Android profile are eligible; secret notifications, synthetic group headers and Nesland's own notifications are excluded. Explicit custom rules may track transient messages, calls and other alerts; no sample text, notification keys, actions or intents are persisted. Only selected metadata and user-entered names, filters and transforms are saved locally, outside portable backup and automation.

Custom tracking displays the latest matching notification per rule independently. Distinct text filters can track different notifications from the same channel; the most specific filter wins for an overlapping notification. It uses actual text, not fabricated measurements or controls. Built-in source fallbacks still require the corresponding source to be enabled; native recognized views take precedence. Existing learned rules retain their original scope until explicitly edited. Existing display rules, privacy, compatibility mode, lock state and source restrictions remain enforced.

Custom notification rules can choose an icon from the local icon catalog and explicitly opt in to opening the notification on a compact tap. The default continues to expand the Island. The live notification, current profile, enabled rule and compatibility state are checked at tap time; a missing or expired click action falls back to expansion. Native learned sources retain their original icon and behavior. No pending intent or notification content is stored.
