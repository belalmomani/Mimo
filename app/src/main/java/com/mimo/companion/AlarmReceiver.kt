package com.mimo.companion

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mimo.companion.habits.HabitMode
import com.mimo.companion.habits.HabitScheduler
import com.mimo.companion.habits.HabitStore
import com.mimo.companion.notifications.NotificationHelper
import com.mimo.companion.prayer.Prayer
import com.mimo.companion.prayer.PrayerScheduler
import com.mimo.companion.prayer.PrayerSettings
import com.mimo.companion.quiet.QuietHours

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_WATER   = "com.mimo.companion.ALARM_WATER"
        const val ACTION_SLEEP   = "com.mimo.companion.ALARM_SLEEP"
        const val ACTION_WAKEUP  = "com.mimo.companion.ALARM_WAKEUP"
        const val ACTION_MOOD    = "com.mimo.companion.ALARM_MOOD"
        const val ACTION_QUOTE   = "com.mimo.companion.ALARM_QUOTE"
        const val ACTION_PRAYER        = "com.mimo.companion.ALARM_PRAYER"
        const val ACTION_PRAYER_DONE   = "com.mimo.companion.PRAYER_DONE"
        const val ACTION_PRAYER_SNOOZE = "com.mimo.companion.PRAYER_SNOOZE"
        const val ACTION_HABIT         = "com.mimo.companion.ALARM_HABIT"
        const val EXTRA_KEY = "key"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Graph.init(context)
        val quiet = QuietHours.isQuietNow(context)
        when (intent.action) {
            ACTION_PRAYER -> {
                val pr = runCatching { Prayer.valueOf(intent.getStringExtra(EXTRA_KEY) ?: "") }.getOrNull()
                if (pr != null && PrayerSettings.enabled(context) && !PrayerSettings.isPrayed(context, pr)) {
                    val msg = PrayerScheduler.defaultMessage(context, pr)
                    NotificationHelper.notifyPrayer(context, pr.nameAr, pr.name, msg)
                    if (!quiet || QuietHours.prayerIgnoresQuiet(context)) {
                        Graph.express("neutral", 8000)
                        Graph.showScreenComment(msg)
                    }
                }
                PrayerScheduler.scheduleNext(context)
            }
            ACTION_PRAYER_DONE -> {
                val pr = runCatching { Prayer.valueOf(intent.getStringExtra(EXTRA_KEY) ?: "") }.getOrNull()
                if (pr != null) PrayerSettings.setPrayed(context, pr, true)
                NotificationHelper.cancelPrayer(context)
                Graph.express("happy", 5000)
                Graph.showScreenComment("الله يتقبل منك")
            }
            ACTION_PRAYER_SNOOZE -> {
                val key = intent.getStringExtra(EXTRA_KEY) ?: ""
                NotificationHelper.cancelPrayer(context)
                PrayerScheduler.snooze(context, key)
            }
            ACTION_HABIT -> {
                val id = intent.getStringExtra(EXTRA_KEY)?.toIntOrNull()
                val h = id?.let { HabitStore.get(context, it) }
                if (h != null && h.enabled) {
                    if (h.mode != HabitMode.SPEAK) NotificationHelper.notifyHabit(context, h.id, h.name, h.text())
                    if (h.mode != HabitMode.NOTIFY && !quiet) Graph.showScreenComment(h.text())
                    HabitScheduler.schedule(context, h)   // الموعد التالي
                }
            }
            ACTION_WATER -> {
                if (!Graph.water.goalReached()) {
                    NotificationHelper.notifyWater(context, Graph.water.glasses.value, Graph.water.dailyGoal)
                    if (!quiet) Graph.showScreenComment("لا تنسَ شرب الماء! 💧")
                }
                // أعد جدولة الساعة القادمة
                AlarmScheduler.scheduleWaterReminder(context)
            }
            ACTION_SLEEP -> {
                NotificationHelper.notifySleepBedtime(context)
                if (!quiet) Graph.showScreenComment("حان وقت النوم 🌙")
            }
            ACTION_WAKEUP -> {
                NotificationHelper.notifySleepWakeup(context)
                if (!quiet) Graph.showScreenComment("صباح الخير! ☀️")
                // أعد جدولة ليلة القادمة
                AlarmScheduler.scheduleSleepAlarms(context)
            }
            ACTION_MOOD -> {
                if (!Graph.mood.loggedToday()) {
                    NotificationHelper.notifyMoodReminder(context)
                    if (!quiet) Graph.showScreenComment("كيف حالك اليوم؟ 😊")
                }
                // أعد جدولة الغد
                AlarmScheduler.scheduleMoodReminder(context)
            }
            ACTION_QUOTE -> {
                val q = com.mimo.companion.quotes.QuoteBank.todayQuote()
                NotificationHelper.notifyDailyQuote(context, "\"${q.text}\" — ${q.author}")
                if (!quiet) Graph.showScreenComment("\"${q.text}\"")
                // أعد جدولة الغد
                AlarmScheduler.scheduleQuoteAlarm(context)
            }
        }
    }
}
