# Localization coverage

Pinned upstream: 6f0d3033924be7c28f1cbfe1585e41bd65c697ed (original Essentials; MIT license).

English and Polish remain maintained base translations. Other languages contain community translations, with Android English fallback for missing text. This count includes app resources only; shared Island Kit coverage is listed separately in the Kit LOCALIZATION_COVERAGE.md.

Only unchanged plain string resources with matching formatting, valid escaping and no old branding are imported. Plurals, arrays, rich markup and ambiguous wording remain for human translation. This is coverage, not a linguistic quality guarantee.

Run `scripts/import_compatible_locales.ps1` to refresh imported resources and this report. Use `scripts/locale_missing_strings.ps1 -Language de` (substitute a canonical language tag) for a JSON list of missing strings and English XML. Add translations in a separate XML resource file; never edit generated upstream imports.

| Language | Imported | Manually translated | App translatable entries | Remaining |
| --- | ---: | ---: | ---: | ---: |
| si | 264 | 14 | 3018 | 2740 |
| ach | 223 | 14 | 3018 | 2781 |
| af | 247 | 14 | 3018 | 2757 |
| ar | 1061 | 14 | 3018 | 1943 |
| bn-BD | 35 | 14 | 3018 | 2969 |
| ca | 297 | 14 | 3018 | 2707 |
| cs | 255 | 14 | 3018 | 2749 |
| da | 238 | 14 | 3018 | 2766 |
| de | 558 | 14 | 3018 | 2446 |
| el | 282 | 14 | 3018 | 2722 |
| es | 610 | 14 | 3018 | 2394 |
| fi | 249 | 14 | 3018 | 2755 |
| fil-PH | 38 | 14 | 3018 | 2966 |
| fr | 382 | 14 | 3018 | 2622 |
| he | 51 | 14 | 3018 | 2953 |
| hi-IN | 29 | 14 | 3018 | 2975 |
| hu | 302 | 14 | 3018 | 2702 |
| id | 324 | 14 | 3018 | 2680 |
| it | 429 | 14 | 3018 | 2575 |
| ja | 710 | 14 | 3018 | 2294 |
| kk | 1069 | 14 | 3018 | 1935 |
| ko | 302 | 14 | 3018 | 2702 |
| ml-IN | 28 | 14 | 3018 | 2976 |
| ne-NP | 36 | 14 | 3018 | 2968 |
| nl | 398 | 14 | 3018 | 2606 |
| no | 285 | 14 | 3018 | 2719 |
| pt-BR | 464 | 14 | 3018 | 2540 |
| pt-PT | 30 | 14 | 3018 | 2974 |
| ro | 248 | 14 | 3018 | 2756 |
| ru | 614 | 14 | 3018 | 2390 |
| sk-SK | 28 | 14 | 3018 | 2976 |
| sr | 275 | 14 | 3018 | 2729 |
| sv | 254 | 14 | 3018 | 2750 |
| ta-IN | 28 | 14 | 3018 | 2976 |
| tr | 605 | 14 | 3018 | 2399 |
| uk | 286 | 14 | 3018 | 2718 |
| vi | 521 | 14 | 3018 | 2483 |
| zh-CN | 574 | 14 | 3018 | 2430 |
| zh-TW | 327 | 14 | 3018 | 2677 |
