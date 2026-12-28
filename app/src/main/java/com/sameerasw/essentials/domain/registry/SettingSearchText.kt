package com.sameerasw.essentials.domain.registry

import java.text.Normalizer

/** Same accent-insensitive matching for the settings search and automation setting picker. */
internal fun normalizeSettingSearch(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace('ł', 'l')
        .trim()
