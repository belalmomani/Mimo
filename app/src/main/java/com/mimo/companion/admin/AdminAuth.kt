package com.mimo.companion.admin

import android.content.Context

/**
 * مصادقة Admin — بيانات الدخول مشفّرة في الكود.
 * في الإنتاج: استبدلها بـ Firebase Auth أو بيانات محفوظة على خادمك.
 *
 * الإيميل والباسورد يُضافان من المستخدم (أنت) أدناه.
 */
object AdminAuth {

    // ← ضع إيميلك وباسوردك هنا قبل البناء
    private const val ADMIN_EMAIL    = "bilalalmomani90@gmail.com"
    private const val ADMIN_PASSWORD = "Ss12345678@"

    private const val PREFS     = "mimo_admin"
    private const val KEY_SESS  = "session_token"

    fun login(email: String, password: String): Boolean =
        email.trim() == ADMIN_EMAIL && password == ADMIN_PASSWORD

    fun saveSession(ctx: Context) {
        val token = java.util.UUID.randomUUID().toString()
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SESS, token).apply()
    }

    fun isLoggedIn(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SESS, null) != null

    fun logout(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_SESS).apply()
    }
}
