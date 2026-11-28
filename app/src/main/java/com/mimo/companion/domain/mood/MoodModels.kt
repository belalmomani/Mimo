package com.mimo.companion.domain.mood

enum class MoodLevel(val labelAr: String, val emoji: String) {
    GREAT("ممتاز", "😄"),
    GOOD("جيد", "🙂"),
    OKAY("عادي", "😐"),
    TIRED("متعب", "😴"),
    STRESSED("متوتر", "😟"),
    SAD("حزين", "😢")
}

data class MoodEntry(
    val level: MoodLevel,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
