package com.mimo.companion

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.mutableStateOf
import com.mimo.companion.ads.RewardedAdProvider
import com.mimo.companion.ads.StubRewardedAdProvider
import com.mimo.companion.companion.EmotionalMemory
import com.mimo.companion.tts.VoiceEvent
import com.mimo.companion.tts.VoiceProfile
import com.mimo.companion.domain.custom.CustomPhrase
import com.mimo.companion.domain.custom.CustomPhraseRepository
import com.mimo.companion.domain.custom.CustomPhraseStore
import com.mimo.companion.domain.custom.PhraseEvent
import com.mimo.companion.domain.dialogue.Dialogue
import com.mimo.companion.domain.mood.MoodLevel
import com.mimo.companion.domain.mood.MoodRepository
import com.mimo.companion.focus.PomodoroManager
import com.mimo.companion.mood.MoodStore
import com.mimo.companion.notifications.NotificationHelper
import com.mimo.companion.points.PointsRepository
import com.mimo.companion.quotes.QuoteBank
import com.mimo.companion.sleep.SleepTracker
import com.mimo.companion.store.StoreRepository
import com.mimo.companion.water.WaterTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.roundToInt

object Graph {
    lateinit var appContext: Context
    lateinit var windowManager: WindowManager
    lateinit var tts: TextToSpeech
    lateinit var dialogue: Dialogue
    lateinit var customPhrases: CustomPhraseRepository
    lateinit var mood: MoodRepository
    lateinit var water: WaterTracker
    lateinit var sleep: SleepTracker
    val pomodoro = PomodoroManager()
    lateinit var points: PointsRepository
    lateinit var storeRepo: StoreRepository
    var rewardedAds: RewardedAdProvider = StubRewardedAdProvider()

    val bubbleText = mutableStateOf("")
    val isBubbleVisible = mutableStateOf(false)
    val characterExpression = mutableStateOf("neutral")

    // ── الوضع الليلي / النهاري ─────────────────────────────────────
    // null = تلقائي (يتبع النظام), true = داكن, false = فاتح
    val darkThemeOverride = mutableStateOf<Boolean?>(null)

    // ── مظهر ميمو العائم ────────────────────────────────────────────
    val charSizeDp = mutableStateOf(96)
    val charAlpha = mutableStateOf(1f)
    /** إخفاء يدوي مؤقت */
    val manuallyHidden = mutableStateOf(false)
    /** إخفاء تلقائي أثناء الفيديو/الألعاب (يتطلب تفعيل قارئ الشاشة) */
    val autoHidden = mutableStateOf(false)
    var autoHideEnabled: Boolean = true

    var layoutParams: WindowManager.LayoutParams? = null
    var posX = 0; var posY = 0

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var initialized = false
    var isFirstLaunch: Boolean = false
        private set

    // هل الخدمة تعمل حالياً (لـ AccessibilityService)
    var isServiceRunning: Boolean = false

    // هل Screen Reader مفعّل
    var screenReaderEnabled: Boolean = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        dialogue = Dialogue()
        customPhrases = CustomPhraseRepository(CustomPhraseStore(context))
        mood = MoodRepository(MoodStore(context))
        water = WaterTracker(context)
        sleep = SleepTracker(context)
        points = PointsRepository(context)
        storeRepo = StoreRepository(context, points)

        val prefs = appContext.getSharedPreferences("mimo_app", android.content.Context.MODE_PRIVATE)
        isFirstLaunch = !prefs.getBoolean("onboarding_done", false)
        if (isFirstLaunch) prefs.edit().putBoolean("onboarding_done", true).apply()

        charSizeDp.value = prefs.getInt("char_size", 96)
        charAlpha.value = prefs.getFloat("char_alpha", 1f)
        autoHideEnabled = prefs.getBoolean("auto_hide", true)

        // استعادة إعداد الثيم المحفوظ
        val themeVal = prefs.getInt("theme_override", -1)
        darkThemeOverride.value = when (themeVal) { 0 -> false; 1 -> true; else -> null }

        NotificationHelper.createChannels(appContext)
        val welcomed = points.giveWelcomeBonus()
        if (welcomed) NotificationHelper.notifyWelcomeBonus(appContext, com.mimo.companion.points.PointsConfig.WELCOME_BONUS)

        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) tts.language = java.util.Locale("ar")
        }

        pomodoro.onWorkStart = { showScreenComment(VoiceProfile.getText(appContext, VoiceEvent.POMODORO_START)) }
        pomodoro.onBreakStart = { showScreenComment(VoiceProfile.getText(appContext, VoiceEvent.POMODORO_BREAK)) }
        pomodoro.onSessionDone = {
            showScreenComment(VoiceProfile.getText(appContext, VoiceEvent.POMODORO_DONE))
            fireEvent(PhraseEvent.REMINDER)
        }

        AlarmScheduler.scheduleAll(appContext)
        com.mimo.companion.prayer.PrayerScheduler.scheduleNext(appContext)
        com.mimo.companion.habits.HabitScheduler.scheduleAll(appContext)
        com.mimo.companion.activity.StepTracker.start(appContext)
        val away = EmotionalMemory.daysAway(appContext)
        EmotionalMemory.updateStreak(appContext)
        if (away >= 2) scope.launch {
            delay(4000)
            withContext(Dispatchers.Main) {
                express("sad", 6000)
                showScreenComment("اشتقت لك! غبت $away أيام، كيف كانت أيامك؟")
            }
        }
        startScheduleLoop()
    }

    fun setDarkTheme(value: Boolean?) {
        darkThemeOverride.value = value
        val prefs = appContext.getSharedPreferences("mimo_app", android.content.Context.MODE_PRIVATE)
        prefs.edit().putInt("theme_override", when (value) { false -> 0; true -> 1; else -> -1 }).apply()
    }

    fun setCharSize(dp: Int) {
        charSizeDp.value = dp.coerceIn(56, 160)
        appContext.getSharedPreferences("mimo_app", Context.MODE_PRIVATE).edit().putInt("char_size", charSizeDp.value).apply()
    }
    fun setCharAlpha(a: Float) {
        charAlpha.value = a.coerceIn(0.3f, 1f)
        appContext.getSharedPreferences("mimo_app", Context.MODE_PRIVATE).edit().putFloat("char_alpha", charAlpha.value).apply()
    }
    fun setAutoHide(v: Boolean) {
        autoHideEnabled = v
        if (!v) autoHidden.value = false
        appContext.getSharedPreferences("mimo_app", Context.MODE_PRIVATE).edit().putBoolean("auto_hide", v).apply()
    }

    private var hideJob: kotlinx.coroutines.Job? = null
    /** يخفي ميمو لعدد من الدقائق ثم يعيده تلقائياً. 0 = إعادة فورية */
    fun hideFor(minutes: Int) {
        hideJob?.cancel()
        if (minutes <= 0) { manuallyHidden.value = false; return }
        manuallyHidden.value = true
        hideJob = scope.launch(Dispatchers.Main) { delay(minutes * 60_000L); manuallyHidden.value = false }
    }

    /** يُلصق النافذة بأقرب حافة أفقية بحركة قصيرة */
    fun snapToEdge(view: android.view.View, params: WindowManager.LayoutParams) {
        val screenW = appContext.resources.displayMetrics.widthPixels
        val w = view.width.takeIf { it > 0 } ?: return
        val target = if (params.x + w / 2 < screenW / 2) 0 else screenW - w
        val anim = android.animation.ValueAnimator.ofInt(params.x, target).apply {
            duration = 180
            addUpdateListener {
                params.x = it.animatedValue as Int
                try { windowManager.updateViewLayout(view, params) } catch (_: Exception) {}
            }
            doOnEndSave(params)
        }
        anim.start()
    }
    private fun android.animation.ValueAnimator.doOnEndSave(params: WindowManager.LayoutParams) {
        addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(a: android.animation.Animator) { savePosition(params.x, params.y) }
        })
    }

    // ── موضع النافذة العائمة ───────────────────────────────────────
    fun savePosition(x: Int, y: Int) {
        appContext.getSharedPreferences("mimo_app", Context.MODE_PRIVATE)
            .edit().putInt("pos_x", x).putInt("pos_y", y).apply()
    }

    fun restorePosition(p: WindowManager.LayoutParams) {
        val prefs = appContext.getSharedPreferences("mimo_app", Context.MODE_PRIVATE)
        p.x = prefs.getInt("pos_x", p.x)
        p.y = prefs.getInt("pos_y", p.y)
    }

    // ── تعبير مؤقت للوجه (يعود للوجه الأساسي بعد المدة) ───────────────
    private var exprJob: kotlinx.coroutines.Job? = null
    fun express(expression: String, ms: Long = 6000) {
        exprJob?.cancel()
        exprJob = scope.launch(Dispatchers.Main) {
            characterExpression.value = expression
            delay(ms)
            characterExpression.value = "neutral"
        }
    }

    fun showScreenComment(text: String) {
        scope.launch(Dispatchers.Main) {
            bubbleText.value = text
            isBubbleVisible.value = true
            voice(text)
            delay(6000)
            isBubbleVisible.value = false
        }
    }

    /** يزيل الرموز التعبيرية والزخارف لكي لا ينطقها الصوت ("نجمة"، "وجه مبتسم"...) */
    fun speakable(text: String): String =
        text.replace(Regex("[\\p{So}\\p{Cs}\\p{Sk}\\u200d\\ufe0f\\u20e3]"), " ")
            .replace(Regex("\\s+"), " ").trim()

    fun voice(text: String) {
        val clean = speakable(text)
        if (clean.isBlank()) return
        if (com.mimo.companion.quiet.QuietHours.isQuietNow(appContext)) return
        if (::tts.isInitialized) tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    fun onTapped() {
        val custom = customPhrases.pickForTap()
        express("happy", 3000)
        if (custom != null) presentCustom(custom)
        else com.mimo.companion.companion.SmartComments.onTap(appContext)
    }

    fun onMoodLogged(level: MoodLevel) {
        val event = when (level) {
            MoodLevel.GREAT    -> VoiceEvent.MOOD_GREAT
            MoodLevel.GOOD     -> VoiceEvent.MOOD_GOOD
            MoodLevel.OKAY     -> VoiceEvent.MOOD_OKAY
            MoodLevel.TIRED    -> VoiceEvent.MOOD_TIRED
            MoodLevel.STRESSED -> VoiceEvent.MOOD_STRESSED
            MoodLevel.SAD      -> VoiceEvent.MOOD_SAD
        }
        EmotionalMemory.setLastMood(appContext, level.name)
        express(when (level) {
            MoodLevel.GREAT -> "excited"; MoodLevel.GOOD -> "happy"; MoodLevel.OKAY -> "neutral"
            MoodLevel.TIRED -> "sleepy"; MoodLevel.STRESSED -> "worried"; MoodLevel.SAD -> "sad"
        })
        showScreenComment(VoiceProfile.getText(appContext, event))
    }

    fun onWaterDrunk(current: Int, goal: Int) {
        express(if (current >= goal) "excited" else "happy", 4000)
        val event = if (current >= goal) VoiceEvent.WATER_GOAL else VoiceEvent.WATER
        val base = VoiceProfile.getText(appContext, event)
        val phrase = if (current < goal) "$base ($current/$goal)" else base
        showScreenComment(phrase)
    }

    fun presentCustom(phrase: CustomPhrase) { showScreenComment(phrase.text) }

    fun fireEvent(event: PhraseEvent) {
        val phrases = customPhrases.allEnabled().filter { it.event == event }
        if (phrases.isNotEmpty()) presentCustom(phrases.random())
    }

    private fun startScheduleLoop() {
        scope.launch {
            while (true) {
                delay(60_000)
                val cal = Calendar.getInstance()
                val h = cal.get(Calendar.HOUR_OF_DAY)
                val m = cal.get(Calendar.MINUTE)

                // Custom SCHEDULE phrases
                val schedulePhrases = customPhrases.allEnabled()
                    .filter { it.event == PhraseEvent.SCHEDULE && it.scheduledHour == h && it.scheduledMinute == m }
                if (schedulePhrases.isNotEmpty())
                    withContext(Dispatchers.Main) { presentCustom(schedulePhrases.random()) }

                // Custom SLEEP phrases (sleepPhrases ≠ Graph.sleep)
                val sleepPhrases = customPhrases.allEnabled().filter { it.event == PhraseEvent.SLEEP }
                if (sleepPhrases.isNotEmpty() && h == 22 && m == 0)
                    withContext(Dispatchers.Main) { presentCustom(sleepPhrases.random()) }

                // Sleep tracker
                if (h == sleep.bedtimeHour && m == sleep.bedtimeMin) {
                    withContext(Dispatchers.Main) { express("yawn", 8000); showScreenComment(VoiceProfile.getText(appContext, VoiceEvent.SLEEP_BED)) }
                    NotificationHelper.notifySleepBedtime(appContext)
                }
                if (h == sleep.wakeHour && m == sleep.wakeMin) {
                    withContext(Dispatchers.Main) { showScreenComment(VoiceProfile.getText(appContext, VoiceEvent.SLEEP_WAKE)) }
                    NotificationHelper.notifySleepWakeup(appContext)
                }

                // Mood reminder 20:00
                if (h == 20 && m == 0 && !mood.loggedToday()) {
                    withContext(Dispatchers.Main) { showScreenComment(VoiceProfile.getText(appContext, VoiceEvent.MOOD_REMINDER)) }
                    NotificationHelper.notifyMoodReminder(appContext)
                }

                // Quote at 08:00
                if (h == 8 && m == 0) {
                    val q = QuoteBank.todayQuote()
                    withContext(Dispatchers.Main) {
                        showScreenComment("\"${q.text}\" — ${q.author}")
                    }
                    NotificationHelper.notifyDailyQuote(appContext, "\"${q.text}\" — ${q.author}")
                }

                // متابعة الأحداث التي ذكرها المستخدم (امتحان، موعد...) — مرة واحدة لكل حدث
                if (h in 9..21 && !com.mimo.companion.quiet.QuietHours.isQuietNow(appContext)) {
                    com.mimo.companion.companion.MemoryFacts.due(appContext).firstOrNull()?.let { f ->
                        com.mimo.companion.companion.MemoryFacts.markAsked(appContext, f.id)
                        withContext(Dispatchers.Main) { express("curious", 7000); showScreenComment("كيف كان الأمر؟ ذكرتَ: «${f.text.take(60)}»") }
                    }
                }
                // التقرير الأسبوعي: الجمعة 18:00 مرة واحدة
                if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY && h == 18 && m == 0 &&
                    !com.mimo.companion.companion.WeeklyReport.alreadySent(appContext)) {
                    com.mimo.companion.companion.WeeklyReport.markSent(appContext)
                    val text = com.mimo.companion.companion.WeeklyReport.generate(appContext)
                    NotificationHelper.notifyWeeklyReport(appContext, text)
                    if (!com.mimo.companion.quiet.QuietHours.isQuietNow(appContext))
                        withContext(Dispatchers.Main) { express("happy", 6000); showScreenComment("جاهز تقريرك الأسبوعي! افتح محادثتي لتراه") }
                }

                // تذكير الحركة (اختياري): لا نفترض الجلوس، فقط نقترح بلطف عند غياب بيانات حركة
                if (com.mimo.companion.activity.StepTracker.enabled(appContext) &&
                    com.mimo.companion.activity.StepTracker.sensorAvailable &&
                    !com.mimo.companion.quiet.QuietHours.isQuietNow(appContext) &&
                    h in com.mimo.companion.activity.StepTracker.remindFrom(appContext)..com.mimo.companion.activity.StepTracker.remindTo(appContext)) {
                    val idleMs = com.mimo.companion.activity.StepTracker.idleMinutes(appContext) * 60_000L
                    val now = System.currentTimeMillis()
                    val lastMove = com.mimo.companion.activity.StepTracker.lastMoveAt()
                    if (lastMove > 0 && now - lastMove > idleMs && now - com.mimo.companion.activity.StepTracker.lastReminderAt() > idleMs) {
                        com.mimo.companion.activity.StepTracker.markReminded()
                        val msg = "ما سجلنا حركة تُذكر من فترة، شو رأيك تتمشى شوي؟"
                        withContext(Dispatchers.Main) { express("playful", 6000); showScreenComment(msg) }
                        NotificationHelper.notifyMove(appContext, msg)
                    }
                }

                // Water reminder hourly 08–21
                if (h in 8..21 && m == 0 && !water.goalReached()) {
                    val pct = (water.glasses.value * 100.0 / water.dailyGoal).roundToInt()
                    withContext(Dispatchers.Main) {
                        showScreenComment("${VoiceProfile.getText(appContext, VoiceEvent.WATER)} ($pct%)")
                    }
                    NotificationHelper.notifyWater(appContext, water.glasses.value, water.dailyGoal)
                }
            }
        }
    }

    fun defaultLayoutParams(): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).also { it.gravity = Gravity.TOP or Gravity.START; it.x = 0; it.y = 100 }
    }
}
