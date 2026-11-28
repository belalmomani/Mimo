package com.mimo.companion.sleep

import android.content.Context

class SleepTracker(context: Context) {
    private val prefs = context.getSharedPreferences("mimo_sleep", Context.MODE_PRIVATE)

    var bedtimeHour: Int
        get() = prefs.getInt("bedtime_h", 22)
        set(v) = prefs.edit().putInt("bedtime_h", v).apply()

    var bedtimeMin: Int
        get() = prefs.getInt("bedtime_m", 0)
        set(v) = prefs.edit().putInt("bedtime_m", v).apply()

    var wakeHour: Int
        get() = prefs.getInt("wake_h", 7)
        set(v) = prefs.edit().putInt("wake_h", v).apply()

    var wakeMin: Int
        get() = prefs.getInt("wake_m", 0)
        set(v) = prefs.edit().putInt("wake_m", v).apply()

    fun logSleep(hoursSlept: Float) {
        prefs.edit().putFloat("last_sleep", hoursSlept)
            .putLong("last_sleep_ts", System.currentTimeMillis()).apply()
    }

    fun lastSleep(): Float = prefs.getFloat("last_sleep", 0f)
}
