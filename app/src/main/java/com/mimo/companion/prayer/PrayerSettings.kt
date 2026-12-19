package com.mimo.companion.prayer

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** إعدادات الصلاة — محلية فقط، لا تُرسل لأي جهة ولا تُستخدم للإعلانات */
object PrayerSettings {
    private const val PREFS = "mimo_prayer"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun enabled(c: Context) = p(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("enabled", v).apply()

    fun cityIndex(c: Context) = p(c).getInt("city", 0).coerceIn(0, Cities.all.lastIndex)
    fun setCityIndex(c: Context, v: Int) = p(c).edit().putInt("city", v).apply()
    fun city(c: Context): City = Cities.all[cityIndex(c)]

    fun method(c: Context): CalcMethod =
        runCatching { CalcMethod.valueOf(p(c).getString("method", CalcMethod.MWL.name)!!) }.getOrDefault(CalcMethod.MWL)
    fun setMethod(c: Context, m: CalcMethod) = p(c).edit().putString("method", m.name).apply()

    /** أي الصلوات يُذكَّر بها */
    fun prayerOn(c: Context, pr: Prayer) = p(c).getBoolean("on_${pr.name}", true)
    fun setPrayerOn(c: Context, pr: Prayer, v: Boolean) = p(c).edit().putBoolean("on_${pr.name}", v).apply()

    /** التذكير قبل الأذان بكم دقيقة (0 = عند الوقت) */
    fun leadMinutes(c: Context) = p(c).getInt("lead", 0)
    fun setLeadMinutes(c: Context, v: Int) = p(c).edit().putInt("lead", v).apply()

    /** مدة التأجيل */
    fun snoozeMinutes(c: Context) = p(c).getInt("snooze", 10)
    fun setSnoozeMinutes(c: Context, v: Int) = p(c).edit().putInt("snooze", v).apply()

    /** عبارة التذكير المخصصة (فارغة = الافتراضية) */
    fun customPhrase(c: Context) = p(c).getString("phrase", "") ?: ""
    fun setCustomPhrase(c: Context, v: String) = p(c).edit().putString("phrase", v.trim()).apply()

    // ── تسجيل "صليت" ──────────────────────────────────────────────
    private fun dayKey() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun isPrayed(c: Context, pr: Prayer) = p(c).getBoolean("done_${dayKey()}_${pr.name}", false)
    fun setPrayed(c: Context, pr: Prayer, v: Boolean) =
        p(c).edit().putBoolean("done_${dayKey()}_${pr.name}", v).apply()

    /** حذف كل سجلات "صليت" */
    fun clearLog(c: Context) {
        val e = p(c).edit()
        p(c).all.keys.filter { it.startsWith("done_") }.forEach { e.remove(it) }
        e.apply()
    }
}
