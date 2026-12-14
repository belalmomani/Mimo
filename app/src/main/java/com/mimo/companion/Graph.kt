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
        EmotionalMemory.updateStreak(appContext)
        startScheduleLoop()
    }

    fun setDarkTheme(value: Boolean?) {
        darkThemeOverride.value = value
        val prefs = appContext.getSharedPreferences("mimo_app", android.content.Context.MODE_PRIVATE)
        prefs.edit().putInt("theme_override", when (value) { false -> 0; true -> 1; else -> -1 }).apply()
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

    fun voice(text: String) {
        if (::tts.isInitialized) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    fun onTapped() {
        val custom = customPhrases.pickForTap()
        if (custom != null) presentCustom(custom)
        else showScreenComment(VoiceProfile.getText(appContext, VoiceEvent.TAP).ifBlank { dialogue.reply().text })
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
        showScreenComment(VoiceProfile.getText(appContext, event))
    }

    fun onWaterDrunk(current: Int, goal: Int) {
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
                    withContext(Dispatchers.Main) { showScreenComment(VoiceProfile.getText(appContext, VoiceEvent.SLEEP_BED)) }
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
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).also { it.gravity = Gravity.TOP or Gravity.START; it.x = 0; it.y = 100 }
    }
}
