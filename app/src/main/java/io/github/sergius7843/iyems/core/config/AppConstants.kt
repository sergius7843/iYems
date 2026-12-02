package io.github.sergius7843.iyems.core.config

object AppConstants {
    const val DATABASE_NAME = "iyems_database"
    const val PREFERENCES_NAME = "iyems_user_preferences"

    // Custom Media3 Session Commands
    const val CMD_TOGGLE_SHUFFLE = "io.github.sergius7843.iyems.CMD_TOGGLE_SHUFFLE"
    const val CMD_TOGGLE_REPEAT = "io.github.sergius7843.iyems.CMD_TOGGLE_REPEAT"
    const val CMD_TOGGLE_STOP_AFTER_TRACK = "io.github.sergius7843.iyems.CMD_TOGGLE_STOP_AFTER_TRACK"
    const val CMD_SET_SLEEP_TIMER = "io.github.sergius7843.iyems.CMD_SET_SLEEP_TIMER"
    const val CMD_CANCEL_SLEEP_TIMER = "io.github.sergius7843.iyems.CMD_CANCEL_SLEEP_TIMER"

    // Session & Intent Extras
    const val EXTRA_STOP_AFTER_TRACK = "extra_stop_after_track"
    const val EXTRA_SLEEP_TIMER_MINUTES = "extra_sleep_timer_minutes"
    const val EXTRA_SLEEP_TIMER_ACTIVE = "extra_sleep_timer_active"
    const val EXTRA_SLEEP_TIMER_REMAINING_MS = "extra_sleep_timer_remaining_ms"
    const val EXTRA_OPEN_PLAYER = "extra_open_player"

    // MediaMetadata Extras
    const val EXTRA_SONG_ID = "extra_song_id"
    const val EXTRA_ALBUM_ID = "extra_album_id"
    const val EXTRA_DURATION_MS = "extra_duration_ms"
    const val EXTRA_MIME_TYPE = "extra_mime_type"
    const val EXTRA_BITRATE = "extra_bitrate"
    const val EXTRA_FOLDER_PATH = "extra_folder_path"
    const val EXTRA_SIZE_BYTES = "extra_size_bytes"
    const val EXTRA_DATE_ADDED = "extra_date_added"
    const val EXTRA_CONTENT_URI = "extra_content_uri"

    // AlbumArt URI prefix
    const val ALBUM_ART_BASE_URI = "content://media/external/audio/albumart"

    // Playback progress polling interval while actively playing
    const val PROGRESS_POLL_INTERVAL_MS = 250L

    // Anti-junk defaults
    const val DEFAULT_MIN_DURATION_SECONDS = 30
    const val ROOT_FOLDER_SENTINEL = "__ROOT__"
    val DEFAULT_JUNK_FOLDER_KEYWORDS = listOf(
        "whatsapp audio",
        "whatsapp voice notes",
        "recordings",
        "notifications",
        "alarms",
        "ringtones"
    )
}
