package com.mimo.companion.habits

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mimo.companion.AlarmReceiver
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

enum class HabitMode(val labelAr: String) { SPEAK("كلام"), NOTIFY("إشعار"), BOTH("كلام + إشعار") }

/** عادة/تذكير يضيفه المستخدم: دواء، دراسة، سقي النباتات، رعاية حيوان... أي شيء */
data class Habit(
    val id: Int,
    val name: String,
    val note: String = "",
    val hour: Int,
    val minute: Int,
    /** أيام الأسبوع: bit0=الأحد ... bit6=السبت. 127 = كل الأيام */
    val daysMask: Int = 127,
    val enabled: Boolean = true,
    val message: String = "",
    val mode: HabitMode = HabitMode.BOTH,
    val snoozeMin: Int = 10
) {
    fun text(): String = message.ifBlank { "تذكير: $name" }
}

object HabitStore {
    private const val PREFS = "mimo_habits"

    fun all(c: Context): List<Habit> {
        val json = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("list", "[]") ?: "[]"
        return try {
            val a = JSONArray(json)
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                Habit(
                    id = o.getInt("id"), name = o.getString("name"), note = o.optString("note"),
                    hour = o.getInt("h"), minute = o.getInt("m"), daysMask = o.optInt("days", 127),
                    enabled = o.optBoolean("on", true), message = o.optString("msg"),
                    mode = runCatching { HabitMode.valueOf(o.optString("mode", "BOTH")) }.getOrDefault(HabitMode.BOTH),
                    snoozeMin = o.optInt("snooze", 10)
                )
            }
        } catch (e: Exception) { emptyList() }
    }

    private fun save(c: Context, list: List<Habit>) {
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().apply {
                put("id", it.id); put("name", it.name); put("note", it.note)
                put("h", it.hour); put("m", it.minute); put("days", it.daysMask)
                put("on", it.enabled); put("msg", it.message); put("mode", it.mode.name); put("snooze", it.snoozeMin)
            })
        }
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("list", a.toString()).apply()
    }

    fun upsert(c: Context, h: Habit) {
        val list = all(c).toMutableList()
        val i = list.indexOfFirst { it.id == h.id }
        if (i >= 0) list[i] = h else list.add(h)
        save(c, list); HabitScheduler.scheduleAll(c)
    }

    fun delete(c: Context, id: Int) {
        HabitScheduler.cancel(c, id)
        save(c, all(c).filter { it.id != id })
    }

    fun newId(c: Context): Int = (all(c).maxOfOrNull { it.id } ?: 0) + 1
    fun get(c: Context, id: Int) = all(c).firstOrNull { it.id == id }
}

object HabitScheduler {
    private const val RC_BASE = 3000
    private const val RC_SNOOZE_BASE = 4000

    private fun pi(c: Context, id: Int, snooze: Boolean = false): PendingIntent =
        PendingIntent.getBroadcast(
            c, (if (snooze) RC_SNOOZE_BASE else RC_BASE) + id,
            Intent(c, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_HABIT; putExtra(AlarmReceiver.EXTRA_KEY, id.toString())
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun setAt(c: Context, at: Long, p: PendingIntent) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) am.set(AlarmManager.RTC_WAKEUP, at, p)
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
    }

    fun cancel(c: Context, id: Int) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pi(c, id)); am.cancel(pi(c, id, true))
    }

    /** أقرب وقت قادم يطابق أيام العادة */
    fun nextTrigger(h: Habit, from: Long = System.currentTimeMillis()): Long? {
        if (h.daysMask == 0) return null
        for (off in 0..7) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = from; add(Calendar.DAY_OF_YEAR, off)
                set(Calendar.HOUR_OF_DAY, h.hour); set(Calendar.MINUTE, h.minute)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val dow = cal.get(Calendar.DAY_OF_WEEK) - 1   // الأحد=0
            if (cal.timeInMillis > from && (h.daysMask shr dow) and 1 == 1) return cal.timeInMillis
        }
        return null
    }

    fun schedule(c: Context, h: Habit) {
        cancel(c, h.id)
        if (!h.enabled) return
        nextTrigger(h)?.let { setAt(c, it, pi(c, h.id)) }
    }

    fun scheduleAll(c: Context) = HabitStore.all(c).forEach { schedule(c, it) }

    fun snooze(c: Context, h: Habit) {
        setAt(c, System.currentTimeMillis() + h.snoozeMin * 60_000L, pi(c, h.id, true))
    }
}
