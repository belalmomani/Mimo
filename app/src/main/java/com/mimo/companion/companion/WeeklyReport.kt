package com.mimo.companion.companion

import android.content.Context
import com.mimo.companion.Graph
import com.mimo.companion.activity.StepTracker
import com.mimo.companion.ai.AiClient
import com.mimo.companion.ai.AiKeyManager
import com.mimo.companion.domain.mood.MoodLevel
import com.mimo.companion.prayer.Prayer
import com.mimo.companion.prayer.PrayerSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** تقرير أسبوعي صادق ودافئ: أرقام حقيقية من بياناتك المحلية، وصياغة اختيارية بالذكاء الاصطناعي */
object WeeklyReport {

    data class Stats(
        val moodCounts: Map<MoodLevel, Int>, val moodDays: Int,
        val waterDaysGoal: Int, val waterAvg: Double,
        val prayedCount: Int, val prayerTracked: Boolean,
        val stepsAvg: Int, val stepsTracked: Boolean
    )

    fun collect(c: Context): Stats {
        val now = System.currentTimeMillis()
        val weekAgo = now - 7 * 86_400_000L
        val moods = Graph.mood.entries.value.filter { it.timestamp >= weekAgo }
        val counts = moods.groupingBy { it.level }.eachCount()

        var goalDays = 0; var glassesSum = 0
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        var prayed = 0; var stepsSum = 0
        val prefsPrayer = c.getSharedPreferences("mimo_prayer", Context.MODE_PRIVATE)
        val prefsAct = c.getSharedPreferences("mimo_activity", Context.MODE_PRIVATE)
        for (i in 0 until 7) {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
            val g = Graph.water.glassesOn(cal)
            glassesSum += g; if (g >= Graph.water.dailyGoal) goalDays++
            val key = fmt.format(cal.time)
            Prayer.values().filter { it.isPrayer }.forEach { if (prefsPrayer.getBoolean("done_${key}_${it.name}", false)) prayed++ }
            stepsSum += prefsAct.getInt("steps_$key", 0)
        }
        return Stats(
            counts, moods.map { (it.timestamp / 86_400_000L) }.distinct().size,
            goalDays, glassesSum / 7.0,
            prayed, PrayerSettings.enabled(c),
            stepsSum / 7, StepTracker.enabled(c) && StepTracker.sensorAvailable
        )
    }

    /** نص محلي صادق بلا ذكاء اصطناعي */
    fun localText(c: Context, s: Stats): String {
        val name = EmotionalMemory.getUserName(c)
        val sb = StringBuilder()
        sb.append(if (name.isNotBlank()) "أسبوعك يا $name:\n" else "أسبوعك:\n")
        if (s.moodDays == 0) sb.append("• لم تسجّل مزاجك هذا الأسبوع، جرّب تسجيله أحياناً لأفهمك أكثر.\n")
        else {
            val top = s.moodCounts.maxByOrNull { it.value }!!.key
            val low = (s.moodCounts[MoodLevel.SAD] ?: 0) + (s.moodCounts[MoodLevel.STRESSED] ?: 0) + (s.moodCounts[MoodLevel.TIRED] ?: 0)
            sb.append("• مزاجك الغالب: ${top.labelAr} ${top.emoji}")
            if (low >= 3) sb.append(" (وكانت أياماً ثقيلة، رفقاً بنفسك)")
            sb.append("\n")
        }
        sb.append("• الماء: أكملت الهدف في ${s.waterDaysGoal} من 7 أيام (المتوسط ${"%.1f".format(s.waterAvg)} أكواب).\n")
        if (s.prayerTracked) sb.append("• سجّلت ${s.prayedCount} صلاة من 35.\n")
        if (s.stepsTracked) sb.append("• متوسط الخطوات ${s.stepsAvg} يومياً.\n")
        sb.append("• سلسلة حضورك: ${EmotionalMemory.getStreak(c)} يوم.")
        return sb.toString()
    }

    /** يُنتج التقرير؛ إن توفر ذكاء اصطناعي يصوغه بدفء (الأرقام نفسها لا تتغير) */
    suspend fun generate(c: Context): String {
        val s = collect(c)
        val local = localText(c, s)
        if (AiKeyManager.activeKey(c).isBlank() && com.mimo.companion.BuildConfig.PROXY_URL.isBlank()) return local
        val sys = "أنت Mimo، مرافق دافئ وصادق. أعطِ تعليقاً من جملتين على هذا الملخص الأسبوعي: اذكر ما يستحق التقدير، وفكرة صغيرة واحدة للأسبوع القادم. لا تخترع أرقاماً، ولا نصائح طبية."
        val r = AiClient.companionChat(c, local, sys, maxTokens = 120, temperature = 0.8)
        return r.getOrNull()?.takeIf { it.isNotBlank() }?.let { "$local\n\n$it" } ?: local
    }

    private fun weekKey(): String = SimpleDateFormat("yyyy-ww", Locale.US).format(Date())
    fun alreadySent(c: Context) = c.getSharedPreferences("mimo_smart", Context.MODE_PRIVATE).getString("report_week", "") == weekKey()
    fun markSent(c: Context) = c.getSharedPreferences("mimo_smart", Context.MODE_PRIVATE).edit().putString("report_week", weekKey()).apply()
}
