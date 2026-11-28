package com.mimo.companion.domain.dialogue

data class DialogueReply(val text: String)

class Dialogue {
    private val replies = listOf(
        "أهلاً! كيف حالك؟ 😊",
        "يوم رائع! 🌟",
        "لا تنسَ شرب الماء 💧",
        "أنت تقوم بعمل رائع!",
        "خذ نفساً عميقاً 🌿",
        "الاستمرارية هي المفتاح 🔑",
        "اليوم يوم منتج! 💪",
        "كيف يسير تركيزك؟ 🍅"
    )

    fun reply(): DialogueReply = DialogueReply(replies.random())
}
