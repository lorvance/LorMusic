package com.lormusic.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class NoticeSwitches private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("notices", Context.MODE_PRIVATE)
    var haptics by mutableStateOf(prefs.getBoolean("haptics", true)); private set
    var parallax by mutableStateOf(prefs.getBoolean("parallax_v110", false)); private set
    var keys by mutableStateOf(prefs.getBoolean("keys", false)); private set
    var sounds by mutableStateOf(prefs.getBoolean("sounds", true)); private set
    var updates by mutableStateOf(prefs.getBoolean("updates", true)); private set
    var tonight by mutableStateOf<String?>(prefs.getString("tonight", null)); private set

    fun haptics(on: Boolean) { haptics = on; prefs.edit().putBoolean("haptics", on).apply() }
    fun parallax(on: Boolean) { parallax = on; prefs.edit().putBoolean("parallax_v110", on).apply() }
    fun keys(on: Boolean) { keys = on; prefs.edit().putBoolean("keys", on).apply() }
    fun sounds(on: Boolean) { sounds = on; prefs.edit().putBoolean("sounds", on).apply() }
    fun updates(on: Boolean) { updates = on; prefs.edit().putBoolean("updates", on).apply() }
    fun tonight(version: String?) {
        tonight = version
        prefs.edit().apply {
            if (version == null) remove("tonight") else putString("tonight", version)
        }.apply()
    }

    companion object {
        @Volatile private var instance: NoticeSwitches? = null
        fun of(context: Context) = instance ?: synchronized(this) {
            instance ?: NoticeSwitches(context.applicationContext).also { instance = it }
        }
    }
}
