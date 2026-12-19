package com.mimo.companion.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityEvent
import com.mimo.companion.Graph

/**
 * خدمة إمكانية الوصول — تراقب نشاط الشاشة وتجعل Mimo يتفاعل معه.
 *
 * يجب تفعيلها يدوياً من: الإعدادات ← إمكانية الوصول ← Mimo Screen Reader
 */
class MimoAccessibilityService : AccessibilityService() {

    private var lastPackage = ""
    private var lastComment = 0L

    override fun onServiceConnected() {
        serviceInfo = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                         AccessibilityEvent.TYPE_VIEW_CLICKED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 3000
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (!Graph.screenReaderEnabled) return

        val pkg = event.packageName?.toString() ?: return
        val now = System.currentTimeMillis()

        // إخفاء ميمو تلقائياً أثناء الفيديو والألعاب، وإعادته عند مغادرتها
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            pkg != "com.mimo.companion" && !pkg.contains("systemui") && !pkg.contains("inputmethod") && !pkg.contains("keyboard")) {
            Graph.autoHidden.value = Graph.autoHideEnabled && isImmersive(pkg)
        }

        when (event.eventType) {

            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                // لا تعلّق على نفس التطبيق مرتين في أقل من 30 ثانية
                if (pkg == lastPackage && now - lastComment < 30_000) return
                lastPackage = pkg
                lastComment = now

                val comment = appComment(pkg)
                if (comment.isNotBlank() && Graph.isServiceRunning) {
                    Graph.showScreenComment(comment)
                }
            }

            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                // تعليق عشوائي خفيف عند الضغط (احتمال 10% فقط لتجنب الإزعاج)
                if (now - lastComment < 60_000) return
                if (Math.random() > 0.10) return
                lastComment = now
                val clicks = listOf(
                    "واصل! 💪", "أحسنت 👏", "يبدو أنك مشغول 😊",
                    "لا تنسَ تمديد ظهرك! 🧘", "كوب ماء؟ 💧"
                )
                if (Graph.isServiceRunning) Graph.showScreenComment(clicks.random())
            }
        }
    }

    override fun onInterrupt() {}

    private fun isImmersive(pkg: String): Boolean =
        pkg.contains("netflix") || pkg.contains("youtube") || pkg.contains("vlc") || pkg.contains("mxtech") ||
        pkg.contains("shahid") || pkg.contains("twitch") || pkg.contains("disney") || pkg.contains("primevideo") ||
        pkg.contains("supercell") || pkg.contains("pubg") || pkg.contains("tencent") || pkg.contains("roblox") ||
        pkg.contains("activision") || pkg.contains("garena") || pkg.contains("mojang") || pkg.contains("game")

    /** تعليق بناءً على اسم حزمة التطبيق */
    private fun appComment(pkg: String): String = when {
        pkg.contains("youtube")    -> "وقت يوتيوب! لا تنسَ تحديد وقت للمشاهدة 🎬"
        pkg.contains("instagram") ||
        pkg.contains("facebook")  ||
        pkg.contains("twitter") ||
        pkg.contains("tiktok")    -> "السوشيال ميديا! خذ استراحة بعد 15 دقيقة 📱"
        pkg.contains("whatsapp") ||
        pkg.contains("telegram")  -> "رسائل! Mimo يحرسك 💬"
        pkg.contains("gmail") ||
        pkg.contains("outlook")   -> "وقت البريد الإلكتروني ✉️"
        pkg.contains("chrome") ||
        pkg.contains("firefox") ||
        pkg.contains("browser")   -> "تصفح الإنترنت — ابقَ فضولياً! 🌐"
        pkg.contains("camera")    -> "وقت التصوير! ابتسم 📷"
        pkg.contains("maps") ||
        pkg.contains("navigation") -> "في الطريق؟ Mimo معك 🗺️"
        pkg.contains("spotify") ||
        pkg.contains("music") ||
        pkg.contains("anghami")   -> "موسيقى! استمتع 🎵"
        pkg.contains("game") ||
        pkg.contains("play.games") -> "وقت الألعاب! استمتع لكن لا تنسَ راحتك 🎮"
        pkg.contains("zoom") ||
        pkg.contains("teams") ||
        pkg.contains("meet")      -> "اجتماع! حظاً موفقاً 💼"
        pkg == "com.mimo.companion" -> ""   // لا نعلّق على أنفسنا
        else -> ""
    }
}
