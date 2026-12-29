# Localization coverage

Pinned upstream: 6f0d3033924be7c28f1cbfe1585e41bd65c697ed (original Essentials; MIT license).

English and Polish are the maintained base languages. The other 39 locales combine community and machine-assisted translations. Android falls back to English for new or missing text. This table counts app resources, including plurals, search keywords and formatted descriptions. The app supplies additional editor translations in `island-kit-translations/src/main/res`.

The import keeps unchanged plain strings with compatible formatting, escaping and branding. App translations take priority. Counts measure coverage only. Native speakers can help refine wording using [the translation editor](TRANSLATIONS.md).

Run `scripts/import_compatible_locales.ps1` to refresh imported resources and this report. Use `scripts/locale_missing_strings.ps1 -Language de` (substitute a canonical language tag) for a JSON list of missing strings and English XML. Add translations in a separate XML resource file; never edit generated upstream imports.

| Language | Imported | App translations | App translatable entries | Remaining |
| --- | ---: | ---: | ---: | ---: |
| si | 259 | 2761 | 3020 | 0 |
| ach | 207 | 2813 | 3020 | 0 |
| af | 245 | 2775 | 3020 | 0 |
| ar | 1037 | 1983 | 3020 | 0 |
| bn-BD | 35 | 2985 | 3020 | 0 |
| ca | 292 | 2728 | 3020 | 0 |
| cs | 247 | 2773 | 3020 | 0 |
| da | 228 | 2792 | 3020 | 0 |
| de | 538 | 2482 | 3020 | 0 |
| el | 269 | 2751 | 3020 | 0 |
| es | 590 | 2430 | 3020 | 0 |
| fi | 240 | 2780 | 3020 | 0 |
| fil-PH | 37 | 2983 | 3020 | 0 |
| fr | 365 | 2655 | 3020 | 0 |
| he | 51 | 2969 | 3020 | 0 |
| hi-IN | 29 | 2991 | 3020 | 0 |
| hu | 294 | 2726 | 3020 | 0 |
| id | 311 | 2709 | 3020 | 0 |
| it | 411 | 2609 | 3020 | 0 |
| ja | 695 | 2325 | 3020 | 0 |
| kk | 1040 | 1980 | 3020 | 0 |
| ko | 292 | 2728 | 3020 | 0 |
| ml-IN | 28 | 2992 | 3020 | 0 |
| ne-NP | 36 | 2984 | 3020 | 0 |
| nl | 388 | 2632 | 3020 | 0 |
| no | 282 | 2738 | 3020 | 0 |
| pt-BR | 441 | 2579 | 3020 | 0 |
| pt-PT | 30 | 2990 | 3020 | 0 |
| ro | 235 | 2785 | 3020 | 0 |
| ru | 589 | 2431 | 3020 | 0 |
| sk-SK | 28 | 2992 | 3020 | 0 |
| sr | 268 | 2752 | 3020 | 0 |
| sv | 245 | 2775 | 3020 | 0 |
| ta-IN | 28 | 2992 | 3020 | 0 |
| tr | 587 | 2433 | 3020 | 0 |
| uk | 280 | 2740 | 3020 | 0 |
| vi | 508 | 2512 | 3020 | 0 |
| zh-CN | 551 | 2469 | 3020 | 0 |
| zh-TW | 316 | 2704 | 3020 | 0 |
