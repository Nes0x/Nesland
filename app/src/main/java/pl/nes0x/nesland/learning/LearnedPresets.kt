package pl.nes0x.nesland.learning

import pl.nes0x.nesland.R

internal enum class LearnedPreset(val label: Int, val transform: LearnedTransform) {
    TIMER_SECONDS(R.string.learn_preset_seconds, LearnedTransform("""(?:^|[^0-9:])(?:[0-9]{1,3}:)?[0-9]{1,3}:([0-9]{2})(?:[^0-9:]|$)""", "{1} s")),
    CLOCK(R.string.learn_preset_time, LearnedTransform("""\b([0-9]{1,2}:[0-9]{2}(?::[0-9]{2})?)\b""", "{1}")),
    PERCENT(R.string.learn_preset_percent, LearnedTransform("""\b([0-9]{1,3}(?:[.,][0-9]+)?)\s*%""", "{1}%")),
    DISTANCE(R.string.learn_preset_distance, LearnedTransform("""(?i)\b([0-9]+(?:[.,][0-9]+)?)\s*(km|mi|m)\b""", "{1} {2}")),
    HEART_RATE(R.string.learn_preset_heart, LearnedTransform("""(?i)\b([0-9]{2,3})\s*(bpm)\b""", "{1} {2}")),
    TEMPERATURE(R.string.learn_preset_temp, LearnedTransform("""(?i)([-+]?[0-9]+(?:[.,][0-9]+)?)\s*(°\s*[CF])""", "{1} {2}")),
    DURATION(R.string.learn_preset_duration, LearnedTransform("""(?i)\b([0-9]+(?:[.,][0-9]+)?)\s*(sec|sek|secs|min|s|h)\b""", "{1} {2}")),
}
