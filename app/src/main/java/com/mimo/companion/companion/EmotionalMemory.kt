package com.mimo.companion.companion

import android.content.Context

/**
 * ذاكرة عاطفية مستمرة لـ Mimo.
 * يحفظ ما يعرفه عن المستخدم ويبني علاقة حقيقية معه.
 */
object EmotionalMemory {

    private const val PREFS = "mimo_emotional"

    // ── ما يعرفه Mimo عن المستخدم ─────────────────────────────────
    fun getUserName(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("user_name", "") ?: ""

    fun setUserName(ctx: Context, name: String) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("user_name", name).apply()

    // ── آخر مزاج مسجّل ───────────────────────────────────────────
    fun setLastMood(ctx: Context, mood: String) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("last_mood", mood)
                   .putLong("last_mood_time", System.currentTimeMillis()).apply()

    fun getLastMood(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("last_mood", "") ?: ""

    fun getLastMoodTime(ctx: Context): Long =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong("last_mood_time", 0L)

    // ── عدد أيام الاستخدام المتواصل (streak) ─────────────────────
    fun getStreak(ctx: Context): Int =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt("streak", 0)

    /** كم يوماً غاب المستخدم قبل هذه الجلسة (0 = كان هنا اليوم أو أمس). يُستدعى قبل updateStreak. */
    fun daysAway(ctx: Context): Int {
        val last = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("last_active_day", 0L)
        if (last == 0L) return 0
        return ((todayMillis() - last) / 86_400_000L).toInt().coerceAtLeast(0)
    }

    fun updateStreak(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastDay = prefs.getLong("last_active_day", 0L)
        val today = todayMillis()
        val yesterday = today - 86_400_000L
        val streak = prefs.getInt("streak", 0)
        val newStreak = when (lastDay) {
            today     -> streak                    // نفس اليوم — لا تغيير
            yesterday -> streak + 1                // يوم متتالي
            else      -> 1                         // انقطع السلسلة
        }
        prefs.edit().putInt("streak", newStreak).putLong("last_active_day", today).apply()
    }

    private fun todayMillis(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    // ── محادثات محفوظة (آخر 20 رسالة) ──────────────────────────
    fun getChatHistory(ctx: Context): List<ChatMessage> {
        val json = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("chat_history", "[]") ?: "[]"
        return try {
            val arr = org.json.JSONArray(json)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                ChatMessage(
                    role    = o.getString("role"),
                    content = o.getString("content"),
                    time    = o.getLong("time")
                )
            }
        } catch (e: Exception) { emptyList() }
    }

    fun addChatMessage(ctx: Context, msg: ChatMessage) {
        val list = getChatHistory(ctx).toMutableList()
        list.add(msg)
        // احتفظ بآخر 20 رسالة فقط
        val trimmed = if (list.size > 20) list.takeLast(20) else list
        val arr = org.json.JSONArray()
        trimmed.forEach { m ->
            arr.put(org.json.JSONObject().apply {
                put("role", m.role)
                put("content", m.content)
                put("time", m.time)
            })
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("chat_history", arr.toString()).apply()
    }

    fun clearHistory(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove("chat_history").apply()
    }

    // ── ملاحظات خاصة يكتبها المستخدم ─────────────────────────────
    fun getNote(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("personal_note", "") ?: ""

    fun setNote(ctx: Context, note: String) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("personal_note", note).apply()
}

data class ChatMessage(
    val role: String,       // "user" أو "assistant"
    val content: String,
    val time: Long = System.currentTimeMillis()
)
