package com.mimo.companion.tts

import android.content.Context

/**
 * حدث الصوت — لكل حدث يمكن تخصيص عبارة TTS خاصة به.
 */
enum class VoiceEvent {
    TAP,           // ضغطة على Mimo
    WATER,         // شرب ماء
    WATER_GOAL,    // إتمام هدف الماء
    MOOD_GREAT,    // مزاج: رائع
    MOOD_GOOD,     // مزاج: جيد
    MOOD_OKAY,     // مزاج: عادي
    MOOD_TIRED,    // مزاج: متعب
    MOOD_STRESSED, // مزاج: متوتر
    MOOD_SAD,      // مزاج: حزين
    POMODORO_START,// بدء بومودورو
    POMODORO_BREAK,// راحة بومودورو
    POMODORO_DONE, // إتمام جلسة
    SLEEP_BED,     // وقت النوم
    SLEEP_WAKE,    // وقت الاستيقاظ
    MORNING,       // اقتباس الصباح
    REMINDER,      // تذكير عام
    MOOD_REMINDER, // تذكير المزاج المسائي
    AI_REPLY,      // رد الذكاء الاصطناعي
}

private const val PREFS = "mimo_voice"

object VoiceProfile {

    /** عبارات افتراضية لكل حدث */
    private val defaults = mapOf(
        VoiceEvent.TAP            to "أنا هنا! كيف حالك؟",
        VoiceEvent.WATER          to "أحسنت، استمر في شرب الماء!",
        VoiceEvent.WATER_GOAL     to "رائع! وصلت لهدف الماء اليومي 💧",
        VoiceEvent.MOOD_GREAT     to "يوم رائع بانتظارك، استمتع به!",
        VoiceEvent.MOOD_GOOD      to "جيد جداً، استمر في تألقك!",
        VoiceEvent.MOOD_OKAY      to "يوم عادي، وهذا مقبول تماماً.",
        VoiceEvent.MOOD_TIRED     to "خذ قسطاً من الراحة، أنت تستحق.",
        VoiceEvent.MOOD_STRESSED  to "تنفّس ببطء، كل شيء سيكون بخير.",
        VoiceEvent.MOOD_SAD       to "أنا هنا معك، الغد أفضل بإذن الله.",
        VoiceEvent.POMODORO_START to "ابدأ التركيز الآن، أنت قادر!",
        VoiceEvent.POMODORO_BREAK to "وقت الراحة، خذ نفساً عميقاً.",
        VoiceEvent.POMODORO_DONE  to "أحسنت! أكملت جلسة تركيز كاملة!",
        VoiceEvent.SLEEP_BED      to "حان وقت النوم، أرِح جسدك.",
        VoiceEvent.SLEEP_WAKE     to "صباح الخير! يوم جديد مليء بالفرص.",
        VoiceEvent.MORNING        to "اقتباس صباح اليوم:",
        VoiceEvent.REMINDER       to "لا تنسَ، أنا هنا معك دائماً.",
        VoiceEvent.MOOD_REMINDER  to "كيف حالك اليوم؟ 😊",
        VoiceEvent.AI_REPLY       to "",   // يُملأ ديناميكياً
    )

    fun getText(ctx: Context, event: VoiceEvent): String {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(event.name, defaults[event] ?: "") ?: ""
    }

    fun setText(ctx: Context, event: VoiceEvent, text: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(event.name, text).apply()
    }

    fun resetAll(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        defaults.forEach { (event, text) -> prefs.putString(event.name, text) }
        prefs.apply()
    }

    fun allDefaults() = defaults
}
