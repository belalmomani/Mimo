package com.mimo.companion.mood

import android.content.Context
import com.mimo.companion.domain.mood.MoodEntry
import com.mimo.companion.domain.mood.MoodLevel

class MoodStore(context: Context) {
    private val prefs = context.getSharedPreferences("mimo_mood", Context.MODE_PRIVATE)

    fun append(entry: MoodEntry) {
        val existing = prefs.getString("entries", "") ?: ""
        val line = "${entry.level.name}|${entry.note}|${entry.timestamp}"
        val updated = if (existing.isBlank()) line else "$existing\n$line"
        prefs.edit().putString("entries", updated).apply()
    }

    fun load(): List<MoodEntry> {
        val raw = prefs.getString("entries", "") ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 3) return@mapNotNull null
            runCatching {
                MoodEntry(MoodLevel.valueOf(parts[0]), parts[1], parts[2].toLong())
            }.getOrNull()
        }
    }
}
