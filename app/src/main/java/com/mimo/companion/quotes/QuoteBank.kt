package com.mimo.companion.quotes

data class Quote(val text: String, val author: String)

object QuoteBank {
    private val quotes = listOf(
        Quote("النجاح ليس نهاية الطريق، والفشل ليس نهاية العالم.", "ونستون تشرشل"),
        Quote("لا تقارن بدايتك ببداية الآخرين في منتصف رحلتهم.", "جون أكوف"),
        Quote("الإنتاجية لا تعني إنجاز المزيد، بل إنجاز الصحيح.", "بريان تريسي"),
        Quote("الوقت أثمن من المال، يمكنك كسب المال ولكن لا يمكنك كسب الوقت.", "جيم رون"),
        Quote("ركّز على ما يمكنك التحكم فيه.", "ماركوس أوريليوس"),
        Quote("كل يوم هو فرصة جديدة للتحسن.", "مجهول"),
        Quote("الصحة ليست كل شيء، لكن بدون الصحة كل شيء لا يساوي شيئًا.", "آرثر شوبنهاور"),
        Quote("العادات الصغيرة تُحدث تغييرات كبيرة.", "جيمس كلير"),
        Quote("اشرب الماء وتذكّر جسدك يستحق الاهتمام.", "مجهول"),
        Quote("النوم الجيد هو أفضل استثمار لصحتك.", "متيو ووكر"),
        Quote("ابدأ بخطوة واحدة صغيرة.", "لاو تزو"),
        Quote("الصبر هو أجمل الفضائل.", "مجهول")
    )

    fun todayQuote(): Quote {
        val day = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
        return quotes[day % quotes.size]
    }

    fun random(): Quote = quotes.random()
}
