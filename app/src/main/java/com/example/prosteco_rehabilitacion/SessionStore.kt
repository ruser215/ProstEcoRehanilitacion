package com.example.prosteco_rehabilitacion

import android.content.Context
import androidx.core.content.edit

enum class Hand(val label: String) {
    LEFT("izquierda"), RIGHT("derecha");

    val opposite get() = if (this == LEFT) RIGHT else LEFT
}

data class SessionConfig(
    val realHand: Hand = Hand.LEFT,
    val exercise: Exercise = Exercise.OPEN_CLOSE,
    val minutes: Int = 5,
    val useFrontCamera: Boolean = false,
)

data class Totals(val sessions: Int, val seconds: Long)

/** Guarda en el teléfono la última configuración y el total practicado. Nunca guarda imágenes. */
class SessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("rehab", Context.MODE_PRIVATE)

    fun loadConfig(): SessionConfig {
        val default = SessionConfig()
        return SessionConfig(
            realHand = Hand.entries.find { it.name == prefs.getString("hand", null) } ?: default.realHand,
            exercise = Exercise.entries.find { it.name == prefs.getString("exercise", null) } ?: default.exercise,
            minutes = prefs.getInt("minutes", default.minutes),
            useFrontCamera = prefs.getBoolean("frontCamera", default.useFrontCamera),
        )
    }

    fun saveConfig(config: SessionConfig) = prefs.edit {
        putString("hand", config.realHand.name)
        putString("exercise", config.exercise.name)
        putInt("minutes", config.minutes)
        putBoolean("frontCamera", config.useFrontCamera)
    }

    fun totals() = Totals(prefs.getInt("sessions", 0), prefs.getLong("seconds", 0))

    fun addSession(elapsedMs: Long) {
        val before = totals()
        prefs.edit {
            putInt("sessions", before.sessions + 1)
            putLong("seconds", before.seconds + elapsedMs / 1000)
        }
    }
}
