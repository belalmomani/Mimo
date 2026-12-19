package com.mimo.companion.companion

import android.content.Context
import com.mimo.companion.Graph
import com.mimo.companion.ai.AiClient
import com.mimo.companion.ai.AiKeyManager
import com.mimo.companion.activity.StepTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray

/**
 * تعليقات ميمو الذكية: كل مرة شيء جديد يناسب وضعك الآن (وقت، مزاج، ماء، خطوات)،
 * مع منع التكرار. إن لم يتوفر ذكاء اصطناعي تُستخدم عبارات محلية متنوعة بنفس السياق.
 */
object SmartComments {
    private const val PREFS = "mimo_smart"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var lastAiAt = 0L
    private const val AI_MIN_GAP_MS = 60_000L

    private fun recent(c: Context): MutableList<String> {
        val raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("recent", "[]") ?: "[]"
        return try { val a = JSONArray(raw); MutableList(a.length()) { a.getString(it) } } catch (e: Exception) { mutableListOf() }
    }

    private fun remember(c: Context, text: String) {
        val l = recent(c); l.add(text)
        val a = JSONArray(); l.takeLast(8).forEach { a.put(it) }
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("recent", a.toString()).apply()
    }

    /** مفتاح حقيقي متاح (مستخدم/أدمن) — نستخدمه للتعليقات التلقائية دون استهلاك حصة المحادثة المجانية */
    private fun hasRealKey(c: Context) = AiKeyManager.activeKey(c).isNotBlank()

    fun onTap(c: Context) {
        val now = System.currentTimeMillis()
        if (hasRealKey(c) && AiKeyManager.canUse(c) && now - lastAiAt > AI_MIN_GAP_MS) {
            lastAiAt = now
            Graph.express("thinking", 2500)
            scope.launch {
                val r = AiClient.companionChat(
                    c, userMessage = "قل لي شيئاً جديداً الآن.",
                    systemPrompt = freshIdeaPrompt(c), maxTokens = 90, temperature = 1.0
                )
                val text = r.getOrNull()?.takeIf { it.isNotBlank() } ?: localLine(c)
                remember(c, text)
                Graph.showScreenComment(text)
            }
        } else {
            val t = localLine(c); remember(c, t); Graph.showScreenComment(t)
        }
    }

    /** فكرة اليوم — تُولَّد مرة واحدة صباحاً، وتفيد المستخدم بشيء جديد فعلاً */
    fun dailyIdea(c: Context, onResult: (String) -> Unit) {
        scope.launch {
            val prompt = freshIdeaPrompt(c) + "\nاكتب «فكرة اليوم»: اقتراحاً عملياً جديداً صغيراً (نشاط، عادة، تأمل، معلومة مفيدة) في جملتين."
            val r = AiClient.companionChat(c, "أعطني فكرة اليوم.", prompt, maxTokens = 140, temperature = 1.0)
            val t = r.getOrNull()?.takeIf { it.isNotBlank() } ?: localLine(c)
            remember(c, t); onResult(t)
        }
    }

    private fun freshIdeaPrompt(c: Context): String {
        val name = EmotionalMemory.getUserName(c).ifBlank { "صديقي" }
        val avoid = recent(c).joinToString(" | ")
        return """
أنت Mimo، مرافق رقمي دافئ يرافق $name على شاشته. اكتب تعليقاً واحداً قصيراً (جملة أو جملتان كحد أقصى) بالعربية.
المطلوب أن يكون جديداً ومفيداً: فكرة صغيرة، سؤال لطيف، معلومة، أو اقتراح مناسب للحظة، وليس مجاملة فارغة ولا تحية.
لا تبدأ بـ "مرحباً" ولا تكتب الاسم أكثر من مرة، ولا تستخدم أكثر من رمز تعبيري واحد في النهاية، ولا تذكر أنك ذكاء اصطناعي.
لا تقدّم نصائح طبية. اقترح بلطف ولا تأمر.
معلومات اللحظة:
${ContextEngine.summaryForAi(c)}
لا تكرّر أياً مما قلته مؤخراً: $avoid
        """.trimIndent()
    }

    // ── عبارات محلية متنوعة تعتمد على السياق ───────────────────────────
    private fun localLine(c: Context): String {
        val name = EmotionalMemory.getUserName(c)
        val w = Graph.water
        val pool = mutableListOf<String>()
        ContextEngine.nextPrayerLine(c)?.let { pool.add(it) }
        when (ContextEngine.partOfDay()) {
            "الصباح" -> pool += listOf("صباح هادئ يبدأ بكوب ماء ونَفَس عميق", "ما رأيك أن تختار أهم مهمة اليوم الآن وتنهيها أولاً؟")
            "الظهر" -> pool += listOf("منتصف النهار: دقيقة تمدد للكتفين تفيد كثيراً", "هل أخذت استراحة قصيرة من الشاشة؟")
            "العصر" -> pool += listOf("طاقة العصر تنخفض عادة، حركة بسيطة قد تنعشك", "جرّب أن تكتب شيئاً واحداً أنجزته اليوم")
            "المساء" -> pool += listOf("المساء وقت جيد لترتيب الغد في ثلاث نقاط", "هل تحب أن نسجّل مزاجك اليوم؟")
            else -> pool += listOf("الليل للراحة، قلّل إضاءة الشاشة قليلاً", "نوم مبكر الليلة قد يغيّر مزاج الغد")
        }
        if (!w.goalReached()) pool.add("شربت ${w.glasses.value} من ${w.dailyGoal} أكواب، كوب جديد الآن؟")
        else pool.add("أكملت هدف الماء اليوم، رائع")
        if (StepTracker.enabled(c) && StepTracker.sensorAvailable && StepTracker.todaySteps.value > 0)
            pool.add("وصلت إلى ${StepTracker.todaySteps.value} خطوة اليوم")
        Graph.mood.todayEntry()?.let {
            if (it.level.name == "SAD" || it.level.name == "STRESSED" || it.level.name == "TIRED")
                pool.add(if (name.isNotBlank()) "$name، أنا بجانبك، خذ الأمر بهدوء" else "أنا بجانبك، خذ الأمر بهدوء")
        }
        val used = recent(c).toSet()
        val fresh = pool.filter { it !in used }
        return (fresh.ifEmpty { pool }).random()
    }
}
