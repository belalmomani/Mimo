package com.mimo.companion.ai

import android.content.Context

/**
 * إدارة مفاتيح AI.
 *
 * الطبقات:
 * 1. مفتاح مدمج مجاني (محدود — للتجربة)
 * 2. مفتاح المستخدم الخاص (يُدخله في الإعدادات)
 * 3. مفتاح Admin (يُدار من لوحة التحكم — لا يراه المستخدم)
 */
object AiKeyManager {

    private const val PREFS       = "mimo_ai"
    private const val KEY_USER    = "user_api_key"
    private const val KEY_TIER    = "user_tier"       // free | pro
    private const val KEY_USAGE   = "daily_usage"
    private const val KEY_USAGE_D = "usage_date"

    // حد الاستخدام المجاني اليومي (عدد الطلبات)
    const val FREE_DAILY_LIMIT = 10

    // المفتاح المدمج المجاني (تضعه أنت — يُخفى في BuildConfig أو hardcoded للتجربة)
    // في الإنتاج: ضعه في BuildConfig.AI_FREE_KEY عبر local.properties
    private const val BUILT_IN_FREE_KEY = ""   // ← ضع مفتاحك المجاني هنا

    enum class Tier { FREE, PRO }

    fun getUserKey(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_USER, "") ?: ""

    fun setUserKey(ctx: Context, key: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_USER, key.trim()).apply()
    }

    fun getTier(ctx: Context): Tier {
        val key = getUserKey(ctx)
        return if (key.isNotBlank()) Tier.PRO else Tier.FREE
    }

    /** المفتاح الفعّال: مفتاح المستخدم إن وجد، وإلا المفتاح المجاني */
    fun activeKey(ctx: Context): String {
        val userKey = getUserKey(ctx)
        if (userKey.isNotBlank()) return userKey
        // مفاتيح الأدمن الصالحة (غير المنتهية)
        val adminKey = try {
            com.mimo.companion.admin.AdminKeyStore.getAll(ctx)
                .firstOrNull { it.expiresAt == 0L || it.expiresAt > System.currentTimeMillis() }?.key
        } catch (e: Exception) { null }
        if (!adminKey.isNullOrBlank()) return adminKey
        return BUILT_IN_FREE_KEY
    }

    /** لا يوجد أي مفتاح — يُستخدم المزود المجاني بلا مفتاح (محدود يومياً) */
    fun isKeyless(ctx: Context) = activeKey(ctx).isBlank()

    /** الذكاء الاصطناعي متاح دائماً: بمفتاح أو بالمزود المجاني */
    fun hasKey(ctx: Context) = true

    // ── حساب الاستخدام اليومي (للخطة المجانية) ──────────────────────
    fun dailyUsage(ctx: Context): Int {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val savedDate = prefs.getString(KEY_USAGE_D, "")
        return if (savedDate == today) prefs.getInt(KEY_USAGE, 0) else 0
    }

    fun incrementUsage(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date())
        val current = dailyUsage(ctx)
        prefs.edit()
            .putString(KEY_USAGE_D, today)
            .putInt(KEY_USAGE, current + 1)
            .apply()
    }

    fun canUse(ctx: Context): Boolean {
        if (getTier(ctx) == Tier.PRO) return true
        return dailyUsage(ctx) < FREE_DAILY_LIMIT
    }

    fun remainingFree(ctx: Context) = maxOf(0, FREE_DAILY_LIMIT - dailyUsage(ctx))
}
