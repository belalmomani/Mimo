package com.mimo.companion

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mimo.companion.notifications.NotificationHelper

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_WATER   = "com.mimo.companion.ALARM_WATER"
        const val ACTION_SLEEP   = "com.mimo.companion.ALARM_SLEEP"
        const val ACTION_WAKEUP  = "com.mimo.companion.ALARM_WAKEUP"
        const val ACTION_MOOD    = "com.mimo.companion.ALARM_MOOD"
        const val ACTION_QUOTE   = "com.mimo.companion.ALARM_QUOTE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Graph.init(context)
        when (intent.action) {
            ACTION_WATER -> {
                if (!Graph.water.goalReached()) {
                    NotificationHelper.notifyWater(context, Graph.water.glasses.value, Graph.water.dailyGoal)
                    Graph.showScreenComment("لا تنسَ شرب الماء! 💧")
                }
                // أعد جدولة الساعة القادمة
                AlarmScheduler.scheduleWaterReminder(context)
            }
            ACTION_SLEEP -> {
                NotificationHelper.notifySleepBedtime(context)
                Graph.showScreenComment("حان وقت النوم 🌙")
            }
            ACTION_WAKEUP -> {
                NotificationHelper.notifySleepWakeup(context)
                Graph.showScreenComment("صباح الخير! ☀️")
                // أعد جدولة ليلة القادمة
                AlarmScheduler.scheduleSleepAlarms(context)
            }
            ACTION_MOOD -> {
                if (!Graph.mood.loggedToday()) {
                    NotificationHelper.notifyMoodReminder(context)
                    Graph.showScreenComment("كيف حالك اليوم؟ 😊")
                }
                // أعد جدولة الغد
                AlarmScheduler.scheduleMoodReminder(context)
            }
            ACTION_QUOTE -> {
                val q = com.mimo.companion.quotes.QuoteBank.todayQuote()
                NotificationHelper.notifyDailyQuote(context, "\"${q.text}\" — ${q.author}")
                Graph.showScreenComment("\"${q.text}\"")
                // أعد جدولة الغد
                AlarmScheduler.scheduleQuoteAlarm(context)
            }
        }
    }
}
