package com.mimo.companion.domain.custom

enum class PhraseEvent(val labelAr: String) {
    TAP("عند اللمس"),
    REMINDER("تذكير"),
    SCHEDULE("وقت محدد"),
    SLEEP("وقت النوم"),
    WATER("تذكير الماء"),
    MOOD("تسجيل المزاج")
}

data class CustomPhrase(
    val id: String,
    val text: String,
    val event: PhraseEvent,
    val enabled: Boolean = true,
    val scheduledHour: Int = -1,
    val scheduledMinute: Int = -1
)
