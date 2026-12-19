package com.mimo.companion.activity

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.mutableStateOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * عدّاد الخطوات — يستخدم مستشعر TYPE_STEP_COUNTER إن وُجد ولا يخترع بيانات إن لم يوجد.
 * المستشعر يعطي إجمالي الخطوات منذ آخر إعادة تشغيل، فنحسب خطوات اليوم بالفرق عن قيمة بداية اليوم.
 */
object StepTracker : SensorEventListener {
    private const val PREFS = "mimo_activity"
    private lateinit var ctx: Context
    private var started = false

    /** خطوات اليوم (قابلة للمراقبة من الواجهة) */
    val todaySteps = mutableStateOf(0)
    /** هل الجهاز يملك مستشعر خطوات؟ */
    var sensorAvailable = false
        private set

    private fun p() = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun dayKey() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // ── الإعدادات ────────────────────────────────────────────────
    fun enabled(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", v).apply()
    fun goal(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("goal", 6000)
    fun setGoal(c: Context, v: Int) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("goal", v).apply()
    /** المدة التي تُعتبر فترة دون نشاط (بالدقائق) */
    fun idleMinutes(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("idle", 90)
    fun setIdleMinutes(c: Context, v: Int) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("idle", v).apply()
    /** نافذة التذكير بالحركة (ساعات) */
    fun remindFrom(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("from", 9)
    fun remindTo(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("to", 21)
    fun setRemindRange(c: Context, from: Int, to: Int) =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("from", from).putInt("to", to).apply()

    fun hasPermission(c: Context): Boolean =
        android.os.Build.VERSION.SDK_INT < 29 ||
            androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.ACTIVITY_RECOGNITION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    // ── التشغيل ──────────────────────────────────────────────────
    /** يُستدعى عند تشغيل التطبيق/الخدمة وعند منح الإذن. آمن للتكرار. */
    fun start(context: Context) {
        ctx = context.applicationContext
        todaySteps.value = p().getInt("steps_${dayKey()}", 0)
        if (started || !enabled(ctx) || !hasPermission(ctx)) return
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        sensorAvailable = sensor != null
        if (sensor == null) return
        started = sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    fun stop() {
        if (!started) return
        (ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager).unregisterListener(this)
        started = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        val total = e.values[0].toInt()
        val today = dayKey()
        val prefs = p()
        var base = prefs.getInt("base_$today", -1)
        // بعد إعادة تشغيل الجهاز يبدأ العدّاد من الصفر => نعيد ضبط القاعدة
        val lastRaw = prefs.getInt("last_raw", -1)
        if (base < 0 || total < lastRaw) {
            base = total - prefs.getInt("steps_$today", 0)
            if (base < 0) base = 0
        }
        val steps = (total - base).coerceAtLeast(0)
        val prev = prefs.getInt("steps_$today", 0)
        val ed = prefs.edit().putInt("base_$today", base).putInt("last_raw", total).putInt("steps_$today", steps)
        if (steps != prev) ed.putLong("last_move_at", System.currentTimeMillis())
        ed.apply()
        todaySteps.value = steps
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    /** آخر وقت لوحظت فيه حركة (0 = لا بيانات) */
    fun lastMoveAt(): Long = if (::ctx.isInitialized) p().getLong("last_move_at", 0L) else 0L

    /** آخر مرة ذكّرنا بالحركة (لمنع التكرار) */
    fun lastReminderAt(): Long = if (::ctx.isInitialized) p().getLong("last_remind", 0L) else 0L
    fun markReminded() { if (::ctx.isInitialized) p().edit().putLong("last_remind", System.currentTimeMillis()).apply() }
}
