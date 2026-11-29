package com.example.animations.ui

import android.content.Context
import androidx.core.content.edit

/**
 * Utility object for persistently managing and storing game high scores using [android.content.SharedPreferences].
 */
object GamePrefs {

    private const val PREFS_NAME = "animation_games_prefs"

    /** SharedPreferences key for Snake game high score. */
    const val KEY_SNAKE_HIGH_SCORE = "snake_high_score"

    /** SharedPreferences key for Runner Dash game high score. */
    const val KEY_RUNNER_HIGH_SCORE = "runner_high_score"

    /** SharedPreferences key for Rocket Game high score. */
    const val KEY_ROCKET_HIGH_SCORE = "rocket_high_score"

    /**
     * Retrieves the persistent high score for a specific game key.
     *
     * @param context The application or activity context.
     * @param gameKey The shared preferences key corresponding to the game.
     * @return The stored high score integer, or 0 if none exists.
     */
    fun getHighScore(context: Context, gameKey: String): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(gameKey, 0)
    }

    /**
     * Saves a new high score persistently if it exceeds the previously stored value.
     *
     * @param context The application or activity context.
     * @param gameKey The shared preferences key corresponding to the game.
     * @param score The new score to check and save.
     */
    fun saveHighScore(context: Context, gameKey: String, score: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getInt(gameKey, 0)
        if (score > current) {
            prefs.edit(commit = false) {
                putInt(gameKey, score)
            }
        }
    }
}
