package com.mimo.companion.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mimo.companion.AlarmReceiver

/** يجدول تنبيه الصلاة القادمة فقط، وبعد إطلاقه يجدول التي تليها (سلسلة). */
object PrayerScheduler {
    private const val RC_NEXT = 200
    private const val RC_SNOOZE = 201

    private fun pi(c: Context, action: String, rc: Int, key: String): PendingIntent =
        PendingIntent.getBroadcast(
            c, rc,
            Intent(c, AlarmReceiver::class.java).apply { this.action = action; putExtra(AlarmReceiver.EXTRA_KEY, key) },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun setAt(c: Context, at: Long, p: PendingIntent) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) am.set(AlarmManager.RTC_WAKEUP, at, p)
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
    }

    fun cancel(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pi(c, AlarmReceiver.ACTION_PRAYER, RC_NEXT, ""))
        am.cancel(pi(c, AlarmReceiver.ACTION_PRAYER, RC_SNOOZE, ""))
    }

    /** يجدول الصلاة المفعّلة القادمة. يُستدعى عند تغيير الإعدادات، وبعد كل تنبيه، وعند الإقلاع. */
    fun scheduleNext(c: Context) {
        cancel(c)
        if (!PrayerSettings.enabled(c)) return
        val city = PrayerSettings.city(c)
        val method = PrayerSettings.method(c)
        val lead = PrayerSettings.leadMinutes(c) * 60_000L
        val now = System.currentTimeMillis()
        for (off in 0..2) {
            val times = PrayerCalculator.today(city, method, off)
            val cand = times.entries
                .filter { it.key.isPrayer && PrayerSettings.prayerOn(c, it.key) && (it.value - lead) > now }
                .minByOrNull { it.value }
            if (cand != null) {
                setAt(c, cand.value - lead, pi(c, AlarmReceiver.ACTION_PRAYER, RC_NEXT, cand.key.name))
                return
            }
        }
    }

    fun snooze(c: Context, prayerKey: String) {
        val at = System.currentTimeMillis() + PrayerSettings.snoozeMinutes(c) * 60_000L
        setAt(c, at, pi(c, AlarmReceiver.ACTION_PRAYER, RC_SNOOZE, prayerKey))
    }

    fun defaultMessage(c: Context, pr: Prayer): String {
        val custom = PrayerSettings.customPhrase(c)
        if (custom.isNotBlank()) return custom
        val lead = PrayerSettings.leadMinutes(c)
        return if (lead > 0) "بقي $lead دقيقة على صلاة ${pr.nameAr}" else "حان وقت صلاة ${pr.nameAr}"
    }
}
