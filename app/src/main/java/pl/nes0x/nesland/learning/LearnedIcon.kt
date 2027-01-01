package pl.nes0x.nesland.learning

import pl.nes0x.nesland.R

/** Stable, bounded icon names rather than version-specific Android resource IDs. */
internal enum class LearnedIcon(val label: Int, val drawable: Int) {
    DEFAULT(R.string.learn_icon_notification, R.drawable.rounded_notifications_24),
    TIMER(R.string.learn_icon_timer, R.drawable.rounded_timer_24),
    ALARM(R.string.island_show_alarm_title, R.drawable.rounded_alarm_24),
    SCHEDULE(R.string.learn_icon_time, R.drawable.rounded_schedule_24),
    SPORTS(R.string.learn_icon_sports, R.drawable.rounded_sports_score_24),
    NAVIGATION(R.string.island_show_navigation_title, R.drawable.rounded_navigation_24),
    LOCATION(R.string.learn_icon_location, R.drawable.rounded_location_on_24),
    DOWNLOAD(R.string.learn_icon_download, R.drawable.rounded_download_24),
    MUSIC(R.string.learn_icon_music, R.drawable.rounded_music_note_24),
    MAIL(R.string.learn_icon_mail, R.drawable.rounded_mail_24),
    SHOPPING(R.string.learn_icon_shopping, R.drawable.rounded_shopping_cart_24),
    CALENDAR(R.string.learn_icon_calendar, R.drawable.rounded_calendar_month_24),
    HEALTH(R.string.learn_icon_health, R.drawable.rounded_monitor_heart_24),
    TRAVEL(R.string.learn_icon_travel, R.drawable.rounded_flight_24),
    FAVORITE(R.string.learn_icon_favorite, R.drawable.rounded_favorite_24),
    STAR(R.string.learn_icon_star, R.drawable.rounded_star_24),
    CHECK(R.string.learn_icon_done, R.drawable.rounded_check_circle_24),
    WARNING(R.string.learn_icon_warning, R.drawable.rounded_warning_24),
}
