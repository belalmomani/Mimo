package com.mimo.companion.domain.custom

import android.content.Context

class CustomPhraseStore(context: Context) {
    private val prefs = context.getSharedPreferences("mimo_custom_phrases", Context.MODE_PRIVATE)

    fun save(phrases: List<CustomPhrase>) {
        val encoded = phrases.joinToString("|") { p ->
            listOf(p.id, p.text, p.event.name, p.enabled.toString(),
                p.scheduledHour.toString(), p.scheduledMinute.toString())
                .joinToString("§")
        }
        prefs.edit().putString("phrases", encoded).apply()
    }

    fun load(): List<CustomPhrase> {
        val raw = prefs.getString("phrases", "") ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split("|").mapNotNull { entry ->
            val parts = entry.split("§")
            if (parts.size < 6) return@mapNotNull null
            runCatching {
                CustomPhrase(
                    id = parts[0],
                    text = parts[1],
                    event = PhraseEvent.valueOf(parts[2]),
                    enabled = parts[3].toBoolean(),
                    scheduledHour = parts[4].toInt(),
                    scheduledMinute = parts[5].toInt()
                )
            }.getOrNull()
        }
    }
}
