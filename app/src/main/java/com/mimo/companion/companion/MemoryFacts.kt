package com.mimo.companion.companion

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** شيء ذكره المستخدم ويريد ميمو أن يتذكره ويسأل عنه لاحقاً */
data class Fact(val id: Long, val text: String, val followUpAt: Long, val asked: Boolean = false)

/**
 * ذاكرة الأحداث: تلتقط جملاً مثل «عندي امتحان غداً» محلياً (بلا إرسالها لأي خدمة)،
 * وتسأل عنها في اليوم التالي. كل شيء قابل للعرض والحذف من شاشة المحادثة.
 */
object MemoryFacts {
    private const val PREFS = "mimo_facts"
    private val EVENT_WORDS = listOf("امتحان", "اختبار", "مقابلة", "موعد", "سفر", "سفرة", "اجتماع", "عملية", "فحص", "تسليم", "مناسبة", "خطوبة", "زفاف", "عرض تقديمي", "ديدلاين")
    private val TRIGGERS = listOf("عندي", "عندنا", "بكرة", "غداً", "غدا", "بعد غد", "سأ", "رح ")

    fun all(c: Context): List<Fact> {
        val raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("list", "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { val o = a.getJSONObject(it); Fact(o.getLong("id"), o.getString("t"), o.getLong("f"), o.optBoolean("a")) }
        } catch (e: Exception) { emptyList() }
    }

    private fun save(c: Context, l: List<Fact>) {
        val a = JSONArray(); l.takeLast(30).forEach { a.put(JSONObject().put("id", it.id).put("t", it.text).put("f", it.followUpAt).put("a", it.asked)) }
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("list", a.toString()).apply()
    }

    fun delete(c: Context, id: Long) = save(c, all(c).filter { it.id != id })
    fun clear(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("list").apply()

    private fun at(daysAhead: Int, hour: Int): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, daysAhead); set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
    }.timeInMillis

    /** يلتقط حدثاً من رسالة المستخدم إن وُجد. يُرجع الحقيقة المحفوظة أو null. */
    fun extract(c: Context, message: String): Fact? {
        val m = message.trim()
        if (m.length < 8 || m.length > 160) return null
        if (EVENT_WORDS.none { m.contains(it) } || TRIGGERS.none { m.contains(it) }) return null
        // متى يسأل: لو قال بعد غد → بعد 3 أيام، لو قال غداً/بكرة → بعد يومين صباحاً، وإلا غداً مساءً
        val follow = when {
            m.contains("بعد غد") -> at(3, 10)
            m.contains("غداً") || m.contains("غدا") || m.contains("بكرة") -> at(2, 10)
            else -> at(1, 18)
        }
        if (all(c).any { it.text == m }) return null
        val f = Fact(System.currentTimeMillis(), m, follow)
        save(c, all(c) + f)
        return f
    }

    /** أحداث حان وقت السؤال عنها */
    fun due(c: Context, now: Long = System.currentTimeMillis()): List<Fact> =
        all(c).filter { !it.asked && it.followUpAt <= now }

    fun markAsked(c: Context, id: Long) = save(c, all(c).map { if (it.id == id) it.copy(asked = true) else it })

    /** ما يُضاف إلى تعليمات الذكاء الاصطناعي */
    fun forPrompt(c: Context): String =
        all(c).filter { !it.asked }.takeLast(5).joinToString("\n") { "- ذكر المستخدم: ${it.text}" }
}
