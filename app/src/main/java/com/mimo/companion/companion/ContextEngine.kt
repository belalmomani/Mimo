package com.mimo.companion.companion

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.mimo.companion.Graph
import com.mimo.companion.activity.StepTracker
import com.mimo.companion.prayer.PrayerCalculator
import com.mimo.companion.prayer.PrayerSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * محرك السياق: يجمع فقط ما سمح به المستخدم ويحوّله إلى ملخص قصير.
 * لا يُرسَل إلى أي خدمة ذكاء اصطناعي أي شيء عن الصلاة أو الموقع (مطابق لسياسة الخصوصية).
 */
object ContextEngine {

    fun partOfDay(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 4..10 -> "الصباح"
        in 11..14 -> "الظهر"
        in 15..17 -> "العصر"
        in 18..21 -> "المساء"
        else -> "الليل"
    }

    fun batteryPercent(c: Context): Int {
        val i: Intent? = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return if (level < 0) -1 else level * 100 / scale
    }

    /** ملخص للمزود الخارجي: وقت، مزاج، ماء، خطوات، بطارية — بلا صلاة ولا موقع */
    fun summaryForAi(c: Context): String {
        val sb = StringBuilder()
        val day = SimpleDateFormat("EEEE", Locale("ar")).format(Date())
        sb.append("الوقت الآن: ${partOfDay()} ($day).\n")
        Graph.mood.todayEntry()?.let { sb.append("مزاج المستخدم اليوم: ${it.level.labelAr}.\n") }
        val w = Graph.water
        sb.append("الماء: ${w.glasses.value} من ${w.dailyGoal} أكواب.\n")
        if (StepTracker.enabled(c) && StepTracker.sensorAvailable)
            sb.append("الخطوات: ${StepTracker.todaySteps.value} من ${StepTracker.goal(c)}.\n")
        val b = batteryPercent(c)
        if (b in 0..20) sb.append("بطارية الهاتف منخفضة ($b%).\n")
        return sb.toString()
    }

    /** السياق المحلي الكامل (لا يغادر الجهاز) — يشمل الصلاة إن فُعّلت */
    fun nextPrayerLine(c: Context): String? {
        if (!PrayerSettings.enabled(c)) return null
        val (pr, at) = PrayerCalculator.next(PrayerSettings.city(c), PrayerSettings.method(c))
        val mins = ((at - System.currentTimeMillis()) / 60_000L).toInt()
        return if (mins in 0..60) "بقي $mins دقيقة على ${pr.nameAr}" else null
    }
}
