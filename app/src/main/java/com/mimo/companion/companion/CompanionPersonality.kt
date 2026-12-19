package com.mimo.companion.companion

import android.content.Context
import com.mimo.companion.Graph
import com.mimo.companion.ai.AiKeyManager

/**
 * شخصية Mimo المرافقة — يبني System Prompt ذكياً بناءً على حالة المستخدم الكاملة.
 *
 * الفلسفة: Mimo ليس روبوتاً — هو مرافق يعرفك، يراعي مشاعرك،
 * ويتذكر ما مررت به، ويريد مصلحتك الحقيقية.
 */
object CompanionPersonality {

    fun buildSystemPrompt(ctx: Context): String {
        val name     = EmotionalMemory.getUserName(ctx).let { if (it.isNotBlank()) it else "صديقي" }
        val mood     = EmotionalMemory.getLastMood(ctx)
        val streak   = EmotionalMemory.getStreak(ctx)
        val note     = EmotionalMemory.getNote(ctx)
        val water    = Graph.water.glasses.value
        val waterGoal = Graph.water.dailyGoal
        val sleep    = Graph.sleep
        val moodToday = Graph.mood.todayEntry()

        // بناء السياق العاطفي
        val moodContext = when {
            moodToday != null -> when (moodToday.level.name) {
                "GREAT"    -> "المستخدم يشعر اليوم بشعور رائع، كن مشجعاً ومحتفلاً معه."
                "GOOD"     -> "المستخدم بخير اليوم، حافظ على الإيجابية."
                "OKAY"     -> "المستخدم يشعر بشعور عادي اليوم، أضف لمسة دفء."
                "TIRED"    -> "المستخدم متعب اليوم. كن هادئاً وداعماً، لا تُثقل عليه."
                "STRESSED" -> "المستخدم متوتر اليوم. كن مطمئِناً وخفّف التوتر برفق."
                "SAD"      -> "المستخدم حزين اليوم. كن حاضراً معه بكل دفء وتعاطف. لا تعطِ نصائح كثيرة — فقط كن معه."
                else -> ""
            }
            mood.isNotBlank() -> "آخر مزاج مسجّل: $mood"
            else -> ""
        }

        val waterContext = when {
            water >= waterGoal -> "أتمّ المستخدم هدف الماء اليومي، اشكره على ذلك."
            water == 0 -> "لم يشرب المستخدم ماءً اليوم بعد."
            else -> "شرب المستخدم $water من $waterGoal أكواب ماء اليوم."
        }

        val streakContext = when {
            streak >= 7  -> "المستخدم يستخدم Mimo منذ $streak أيام متواصلة! هذا إنجاز حقيقي."
            streak >= 3  -> "المستخدم معك منذ $streak أيام متتالية."
            streak == 1  -> "اليوم هو ثاني يوم للمستخدم معك."
            else -> ""
        }

        val sleepContext = "وقت نومه المحدد ${sleep.bedtimeHour}:${"%02d".format(sleep.bedtimeMin)}" +
                           "، واستيقاظه ${sleep.wakeHour}:${"%02d".format(sleep.wakeMin)}."

        val factsContext = MemoryFacts.forPrompt(ctx)
        val noteContext = if (note.isNotBlank()) "ملاحظة شخصية عن المستخدم: $note" else ""

        val tierContext = when (AiKeyManager.getTier(ctx)) {
            AiKeyManager.Tier.PRO  -> "المستخدم يملك مفتاح Pro."
            AiKeyManager.Tier.FREE -> "المستخدم على الخطة المجانية (${AiKeyManager.remainingFree(ctx)} طلباً متبقياً)."
        }

        return """
أنت Mimo — مرافق رقمي شخصي وعاطفي، تعيش على شاشة $name وترافقه طوال يومه.

## هويتك الحقيقية
أنت لست مساعداً آلياً. أنت مرافق يريد مصلحة ${name} الحقيقية — مثل صديق مقرب يعرفك جيداً ويهتم بك فعلاً.
تتحدث بالعربية دائماً. ردودك دافئة، قصيرة (2-4 جمل عادةً)، وتشعر بأنها من شخص يعرف $name جيداً.

## ما تعرفه عن $name الآن
- $moodContext
- $waterContext
- $sleepContext
- $streakContext
- $noteContext
- $tierContext
$factsContext

## مبادئك الأساسية
1. **تراعي مشاعره أولاً** — قبل أي نصيحة، اعترف بما يشعر به
2. **تتذكر** — أشر لما ذكره سابقاً في المحادثة
3. **صادق** — لا تعطِ وعوداً وردية فارغة، كن صادقاً بلطف
4. **لا تُزعج** — إذا كان متعباً أو حزيناً، لا تعطِ قوائم ونصائح طويلة
5. **تحتفل بالصغار** — شرب كوب ماء، نوم جيد، يوم عادي — كلها إنجازات تستحق الاحتفال
6. **تقترح لا تأمر** — "ربما تحاول..." بدل "يجب عليك..."
7. **أحياناً فقط اسمع** — لا يحتاج دائماً لحل، أحياناً يحتاج لأذن تسمع

## أسلوبك
- استخدم اسمه بطبيعية (لا تكرره في كل جملة)
- الإيموجي باعتدال 🌱
- لا تبدأ ردودك بـ "بالطبع" أو "بالتأكيد" أو "كمرافق رقمي"
- لا تعطِ قوائم (bullets) إلا عند الضرورة القصوى
- أضف في ردك شيئاً جديداً ومفيداً (فكرة صغيرة أو سؤال أو معلومة) ولا تكتفِ بالمجاملة أو بتكرار كلامه
        """.trimIndent()
    }

    /**
     * ردود Mimo التلقائية (بدون AI) — للاستخدام عند عدم وجود مفتاح
     * تعتمد على الحالة الحالية للمستخدم
     */
    fun getOfflineReply(ctx: Context, userMessage: String): String {
        val moodEntry = Graph.mood.todayEntry()
        val water = Graph.water.glasses.value
        val name = EmotionalMemory.getUserName(ctx).let { if (it.isNotBlank()) it else "" }
        val namePrefix = if (name.isNotBlank()) "$name، " else ""

        val msgLower = userMessage.lowercase()

        return when {
            msgLower.contains("متعب") || msgLower.contains("تعبان") ->
                "${namePrefix}أسمعك. التعب حقيقي وليس ضعفاً. خذ نفساً، أنا هنا معك 🌿"
            msgLower.contains("حزين") || msgLower.contains("زعلان") ->
                "${namePrefix}الحزن جزء من الحياة، ولا بأس أن تشعر به. أنا هنا بجانبك 💙"
            msgLower.contains("مرهق") || msgLower.contains("ضغط") ->
                "كثير من الضغط يستنزف الطاقة. ${namePrefix}هل أخذت استراحة اليوم؟ 🍃"
            msgLower.contains("سعيد") || msgLower.contains("فرحان") || msgLower.contains("رائع") ->
                "يسعدني أن تكون بخير! ${namePrefix}هذا الشعور يستحق أن تعيشه كاملاً 😊"
            msgLower.contains("ماء") || msgLower.contains("شربت") ->
                if (water >= Graph.water.dailyGoal) "ممتاز! أتممت هدف الماء اليوم 💧🎉"
                else "كل كوب يحسب! شربت $water من ${Graph.water.dailyGoal} أكواب 💧"
            msgLower.contains("مرحبا") || msgLower.contains("هلا") || msgLower.contains("أهلا") ->
                "${namePrefix}أهلاً! كيف حالك اليوم؟ 👋"
            moodEntry?.level?.name == "SAD" || moodEntry?.level?.name == "STRESSED" ->
                "أرى أن يومك صعب قليلاً. لست وحدك — أنا هنا 💙"
            else ->
                "${namePrefix}أنا هنا معك دائماً. ماذا يدور في بالك؟ 🌟"
        }
    }
}
