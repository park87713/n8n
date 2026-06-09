package com.deliverynotes.app.data

import android.content.Context

/** Lightweight user settings backed by SharedPreferences. */
class SettingsStore(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Radius (metres) within which a saved note counts as "here". */
    var matchRadiusMeters: Float
        get() = prefs.getFloat(KEY_RADIUS, DEFAULT_RADIUS)
        set(value) = prefs.edit().putFloat(KEY_RADIUS, value).apply()

    /** Whether to speak the briefing aloud (TTS) when a note is shown. */
    var voiceEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOICE, true)
        set(value) = prefs.edit().putBoolean(KEY_VOICE, value).apply()

    companion object {
        private const val KEY_RADIUS = "match_radius_m"
        private const val KEY_VOICE = "voice_enabled"
        const val DEFAULT_RADIUS = 40f
    }
}
