package com.mimo.companion.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.mimo.companion.MainActivity
import com.mimo.companion.R

object NotificationHelper {
    const val CHANNEL_WATER    = "mimo_water"
    const val CHANNEL_SLEEP    = "mimo_sleep"
    const val CHANNEL_POMODORO = "mimo_pomodoro"
    const val CHANNEL_MOOD     = "mimo_mood"
    const val CHANNEL_QUOTE    = "mimo_quote"
    const val CHANNEL_POINTS   = "mimo_points"
    const val CHANNEL_FLOATING = "mimo_floating"

    const val ID_WATER    = 100
    const val ID_SLEEP    = 101
    const val ID_POMODORO = 102
    const val ID_MOOD     = 103
    const val ID_QUOTE    = 104
    const val ID_POINTS   = 105

    fun createChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        listOf(
            Triple(CHANNEL_WATER,    "تذكير الماء",             NotificationManager.IMPORTANCE_DEFAULT),
            Triple(CHANNEL_SLEEP,    "تذكير النوم",             NotificationManager.IMPORTANCE_HIGH),
            Triple(CHANNEL_POMODORO, "جلسة بومودورو",           NotificationManager.IMPORTANCE_HIGH),
            Triple(CHANNEL_MOOD,     "مزاجي اليومي",            NotificationManager.IMPORTANCE_DEFAULT),
            Triple(CHANNEL_QUOTE,    "اقتباس اليوم",            NotificationManager.IMPORTANCE_LOW),
            Triple(CHANNEL_POINTS,   "النقاط والمكافآت",        NotificationManager.IMPORTANCE_DEFAULT),
            Triple(CHANNEL_FLOATING, "Mimo – يعمل في الخلفية", NotificationManager.IMPORTANCE_LOW),
        ).forEach { (id, name, importance) ->
            nm.createNotificationChannel(NotificationChannel(id, name, importance))
        }
    }

    fun notifyWater(context: Context, glasses: Int, goal: Int) {
        val remaining = goal - glasses
        val msg = when {
            remaining <= 0 -> "أحسنت! وصلت لهدفك اليومي من الماء 🎉"
            remaining == 1 -> "كوب واحد متبقٍّ لتكمل هدفك 💧"
            else           -> "اشرب ماءً! تبقّى $remaining أكواب 💧"
        }
        show(context, CHANNEL_WATER, ID_WATER, "تذكير الماء", msg)
    }

    fun notifySleepBedtime(context: Context) =
        show(context, CHANNEL_SLEEP, ID_SLEEP, "وقت النوم 😴", "حان وقت النوم!")

    fun notifySleepWakeup(context: Context) =
        show(context, CHANNEL_SLEEP, ID_SLEEP, "صباح الخير ☀️", "وقت الاستيقاظ — يوم جديد!")

    fun notifyMoodReminder(context: Context) =
        show(context, CHANNEL_MOOD, ID_MOOD, "كيف حالك؟ 😊", "لم تسجّل مزاجك اليوم بعد!")

    fun notifyDailyQuote(context: Context, quote: String) =
        show(context, CHANNEL_QUOTE, ID_QUOTE, "اقتباس اليوم ✨", quote)

    fun notifyPointsEarned(context: Context, amount: Int, total: Int) =
        show(context, CHANNEL_POINTS, ID_POINTS, "ربحت $amount نقطة! 🌟", "رصيدك: $total نقطة")

    fun notifyWelcomeBonus(context: Context, amount: Int) =
        show(context, CHANNEL_POINTS, ID_POINTS, "مرحباً بك في Mimo! 🎊", "حصلت على $amount نقطة كمكافأة ترحيب")

    private fun show(context: Context, channelId: String, notifId: Int, title: String, message: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(context, notifId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(notifId, notif)
    }
}
