package com.mimo.companion

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mimo.companion.ui.NotifSettings
import java.util.Calendar

object AlarmScheduler {

    private fun alarmManager(context: Context) =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun pendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setExactAlarm(context: Context, triggerAtMs: Long, pi: PendingIntent) {
        val am = alarmManager(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            // fallback: inexact
            am.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }

    // ── ماء: بفترة قابلة للتخصيص (30/60/90 دقيقة) من 08:00 إلى 21:00 ─
    fun scheduleWaterReminder(context: Context) {
        if (!NotifSettings.isOn(context, NotifSettings.WATER_ON)) return
        val intervalMin = NotifSettings.waterIntervalMin(context).toLong()
        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, intervalMin.toInt())
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        if (h in 8..21) {
            setExactAlarm(context, cal.timeInMillis, pendingIntent(context, AlarmReceiver.ACTION_WATER, 100))
        }
    }

    fun scheduleAllWaterReminders(context: Context) {
        // أول تذكير: 08:00 اليوم أو الغد
        val cal = nextOccurrence(8, 0)
        setExactAlarm(context, cal.timeInMillis, pendingIntent(context, AlarmReceiver.ACTION_WATER, 100))
    }

    // ── نوم: bedtime + wakeup ─────────────────────────────────────────
    fun scheduleSleepAlarms(context: Context) {
        Graph.init(context)
        val bedCal = nextOccurrence(Graph.sleep.bedtimeHour, Graph.sleep.bedtimeMin)
        setExactAlarm(context, bedCal.timeInMillis, pendingIntent(context, AlarmReceiver.ACTION_SLEEP, 101))

        val wakeCal = nextOccurrence(Graph.sleep.wakeHour, Graph.sleep.wakeMin)
        setExactAlarm(context, wakeCal.timeInMillis, pendingIntent(context, AlarmReceiver.ACTION_WAKEUP, 102))
    }

    // ── مزاج: كل يوم 20:00 ───────────────────────────────────────────
    fun scheduleMoodReminder(context: Context) {
        val cal = nextOccurrence(20, 0)
        setExactAlarm(context, cal.timeInMillis, pendingIntent(context, AlarmReceiver.ACTION_MOOD, 103))
    }

    // ── اقتباس: كل يوم 08:00 ─────────────────────────────────────────
    fun scheduleQuoteAlarm(context: Context) {
        val cal = nextOccurrence(8, 0)
        setExactAlarm(context, cal.timeInMillis, pendingIntent(context, AlarmReceiver.ACTION_QUOTE, 104))
    }

    // ── جدولة الكل دفعة واحدة (يراعي إعدادات التنبيهات) ────────────
    fun scheduleAll(context: Context) {
        if (NotifSettings.isOn(context, NotifSettings.WATER_ON))
            scheduleAllWaterReminders(context)
        if (NotifSettings.isOn(context, NotifSettings.SLEEP_ON))
            scheduleSleepAlarms(context)
        if (NotifSettings.isOn(context, NotifSettings.MOOD_ON))
            scheduleMoodReminder(context)
        if (NotifSettings.isOn(context, NotifSettings.QUOTE_ON))
            scheduleQuoteAlarm(context)
    }

    // ── إلغاء الكل ───────────────────────────────────────────────────
    fun cancelAll(context: Context) {
        val am = alarmManager(context)
        listOf(
            pendingIntent(context, AlarmReceiver.ACTION_WATER,  100),
            pendingIntent(context, AlarmReceiver.ACTION_SLEEP,  101),
            pendingIntent(context, AlarmReceiver.ACTION_WAKEUP, 102),
            pendingIntent(context, AlarmReceiver.ACTION_MOOD,   103),
            pendingIntent(context, AlarmReceiver.ACTION_QUOTE,  104),
        ).forEach { am.cancel(it) }
    }

    // ── مساعد: أقرب وقوع قادم لـ h:m (اليوم أو الغد) ───────────────
    private fun nextOccurrence(hour: Int, minute: Int): Calendar {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal
    }
}
