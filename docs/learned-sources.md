# Teach the Island

The shared local text fallback is accessible from the Google Sports, navigation, timer and live-update source settings, and from Island > Sources > Learned sources.

1. Start an activity with an ongoing Android notification and select it in the learning sheet.
2. Choose title, details or both. The preview shows the same compact content as the fallback.
3. Optionally select advanced extraction, a ready-made expression or a custom RE2 regular expression. The template supports {0} for the first full match and {1}, {2}, etc. for captures. For example, `([0-9]+) s` and `Remaining {1} s`. No match means no fallback item; no number is guessed.
4. Save the type. The original source must be enabled. Existing source presentation rules and native controls take precedence; learned text never fabricates a score, navigation direction, progress value or timer action.

The selection is limited to readable ongoing/promoted ongoing notifications (plus Google notifications with explicit sports and live indicators). Calls, messages, secret notifications, other profiles and group summaries are excluded. Rules match an exact package, notification channel and category. They never store an example's text, key, actions or intent. Only explicit user-entered expressions/templates and the selected metadata persist. These settings are excluded from portable backups and automation. The selection can be forgotten, edited or paused.

The fallback is transient, display-only and at most one item per enabled source. It is not a native timer engine or remote-view parser. It is released immediately on screen lock, compatibility pause, service stop, notification removal or loss of access. If native source data becomes available, it takes precedence. The Google Sports fallback does not display known finals or bypass explicit team/field filters. Timer app and recording filters and navigation driving restrictions remain in effect. RE2/J bounds pattern length, input length and output size and prevents unbounded backtracking in user-authored expressions.
