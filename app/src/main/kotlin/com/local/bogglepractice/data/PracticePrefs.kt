package com.local.bogglepractice.data

import android.content.Context
import com.local.bogglepractice.game.GameConfig
import com.local.bogglepractice.game.ScoringMode

class PracticePrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): GameConfig = GameConfig(
        gridSize = prefs.getInt(KEY_GRID, 4).coerceIn(4, 6),
        durationSeconds = GameConfig.clampDuration(prefs.getInt(KEY_DURATION, 180)),
        untimed = prefs.getBoolean(KEY_UNTIMED, false),
        roundsPerSession = prefs.getInt(KEY_ROUNDS, 1).takeIf { it in GameConfig.SESSION_ROUND_OPTIONS } ?: 1,
        minLength = prefs.getInt(KEY_MIN_LEN, 4).coerceIn(3, 5),
        scoringMode = runCatching {
            ScoringMode.valueOf(prefs.getString(KEY_SCORING, ScoringMode.CLASSIC.name)!!)
        }.getOrDefault(ScoringMode.CLASSIC),
        countdownEnabled = prefs.getBoolean(KEY_COUNTDOWN, true),
        graceFinishEnabled = prefs.getBoolean(KEY_GRACE, true),
        tapToSpell = prefs.getBoolean(KEY_TAP, false),
        // Practice aids default strictly to OFF as requested
        showRemainingCount = prefs.getBoolean(KEY_SHOW_REM, false),
        showLengthBreakdown = prefs.getBoolean(KEY_SHOW_BREAK, false),
        hintsEnabled = prefs.getBoolean(KEY_HINTS, false),
        qualityFilter = prefs.getBoolean(KEY_QUALITY, true),
        soundEnabled = prefs.getBoolean(KEY_SOUND, true),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
    )

    fun saveConfig(config: GameConfig) {
        prefs.edit()
            .putInt(KEY_GRID, config.gridSize)
            .putInt(KEY_DURATION, GameConfig.clampDuration(config.durationSeconds))
            .putBoolean(KEY_UNTIMED, config.untimed)
            .putInt(KEY_ROUNDS, config.roundsPerSession)
            .putInt(KEY_MIN_LEN, config.minLength)
            .putString(KEY_SCORING, config.scoringMode.name)
            .putBoolean(KEY_COUNTDOWN, config.countdownEnabled)
            .putBoolean(KEY_GRACE, config.graceFinishEnabled)
            .putBoolean(KEY_TAP, config.tapToSpell)
            .putBoolean(KEY_SHOW_REM, config.showRemainingCount)
            .putBoolean(KEY_SHOW_BREAK, config.showLengthBreakdown)
            .putBoolean(KEY_HINTS, config.hintsEnabled)
            .putBoolean(KEY_QUALITY, config.qualityFilter)
            .putBoolean(KEY_SOUND, config.soundEnabled)
            .putBoolean(KEY_HAPTICS, config.hapticsEnabled)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "boggle_practice_prefs"
        private const val KEY_GRID = "grid_size"
        private const val KEY_DURATION = "duration_sec"
        private const val KEY_UNTIMED = "untimed"
        private const val KEY_ROUNDS = "rounds_per_session"
        private const val KEY_MIN_LEN = "min_length"
        private const val KEY_SCORING = "scoring_mode"
        private const val KEY_COUNTDOWN = "countdown_enabled"
        private const val KEY_GRACE = "grace_enabled"
        private const val KEY_TAP = "tap_to_spell"
        private const val KEY_SHOW_REM = "show_remaining_count"
        private const val KEY_SHOW_BREAK = "show_length_breakdown"
        private const val KEY_HINTS = "hints_enabled"
        private const val KEY_QUALITY = "quality_filter"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
    }
}
