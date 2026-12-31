# Localization coverage

Pinned upstream: 6f0d3033924be7c28f1cbfe1585e41bd65c697ed (original Essentials; MIT license).

English and Polish are the maintained base languages. The other 39 locales combine community and machine-assisted translations. Android falls back to English for new or missing text. This table counts app resources, including plurals, search keywords and formatted descriptions. Shared editor translations live in Island Kit and are counted separately.

The table is a snapshot of the last upstream import. For current keys and per-locale availability, use the generated `app/src/main/assets/translation_keys.txt` and `translation_coverage.txt`. A previously complete import can still use English fallback for newer settings.

The import keeps unchanged plain strings with compatible formatting, escaping and branding. App translations take priority. Counts measure coverage only. Native speakers can help refine wording using [the translation editor](TRANSLATIONS.md).

Run `scripts/import_compatible_locales.ps1` to refresh imported resources and this report. Use `scripts/locale_missing_strings.ps1 -Language de` (substitute a canonical language tag) for a JSON list of missing strings and English XML. Add translations in a separate XML resource file; never edit generated upstream imports.

| Language | Imported | App translations | App translatable entries | Remaining |
| --- | ---: | ---: | ---: | ---: |
| si | 259 | 2763 | 3022 | 0 |
| ach | 207 | 2815 | 3022 | 0 |
| af | 245 | 2777 | 3022 | 0 |
| ar | 1037 | 1985 | 3022 | 0 |
| bn-BD | 35 | 2987 | 3022 | 0 |
| ca | 292 | 2730 | 3022 | 0 |
| cs | 247 | 2775 | 3022 | 0 |
| da | 228 | 2794 | 3022 | 0 |
| de | 538 | 2484 | 3022 | 0 |
| el | 269 | 2753 | 3022 | 0 |
| es | 590 | 2432 | 3022 | 0 |
| fi | 240 | 2782 | 3022 | 0 |
| fil-PH | 37 | 2985 | 3022 | 0 |
| fr | 365 | 2657 | 3022 | 0 |
| he | 51 | 2971 | 3022 | 0 |
| hi-IN | 29 | 2993 | 3022 | 0 |
| hu | 294 | 2728 | 3022 | 0 |
| id | 311 | 2711 | 3022 | 0 |
| it | 411 | 2611 | 3022 | 0 |
| ja | 695 | 2327 | 3022 | 0 |
| kk | 1040 | 1982 | 3022 | 0 |
| ko | 292 | 2730 | 3022 | 0 |
| ml-IN | 28 | 2994 | 3022 | 0 |
| ne-NP | 36 | 2986 | 3022 | 0 |
| nl | 388 | 2634 | 3022 | 0 |
| no | 282 | 2740 | 3022 | 0 |
| pt-BR | 441 | 2581 | 3022 | 0 |
| pt-PT | 30 | 2992 | 3022 | 0 |
| ro | 235 | 2787 | 3022 | 0 |
| ru | 589 | 2433 | 3022 | 0 |
| sk-SK | 28 | 2994 | 3022 | 0 |
| sr | 268 | 2754 | 3022 | 0 |
| sv | 245 | 2777 | 3022 | 0 |
| ta-IN | 28 | 2994 | 3022 | 0 |
| tr | 587 | 2435 | 3022 | 0 |
| uk | 280 | 2742 | 3022 | 0 |
| vi | 508 | 2514 | 3022 | 0 |
| zh-CN | 551 | 2471 | 3022 | 0 |
| zh-TW | 316 | 2706 | 3022 | 0 |
