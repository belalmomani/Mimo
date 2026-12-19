package com.mimo.companion.quiet

import android.content.Context
import java.util.Calendar

/** ساعات الصمت: لا كلام ولا فقاعات تلقائية (تبقى التنبيهات المهمة كالصلاة إن اختار المستخدم) */
object QuietHours {
    private const val PREFS = "mimo_quiet"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun enabled(c: Context) = p(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("enabled", v).apply()
    fun startHour(c: Context) = p(c).getInt("start", 23)
    fun endHour(c: Context) = p(c).getInt("end", 7)
    fun setRange(c: Context, start: Int, end: Int) = p(c).edit().putInt("start", start).putInt("end", end).apply()

    /** هل الصلاة تتجاوز ساعات الصمت؟ */
    fun prayerIgnoresQuiet(c: Context) = p(c).getBoolean("prayer_ignores", true)
    fun setPrayerIgnoresQuiet(c: Context, v: Boolean) = p(c).edit().putBoolean("prayer_ignores", v).apply()

    fun isQuietNow(c: Context): Boolean {
        if (!enabled(c)) return false
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val s = startHour(c); val e = endHour(c)
        return if (s == e) false else if (s < e) h in s until e else (h >= s || h < e)
    }
}
