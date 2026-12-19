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

    /** دخول محلي — للتجربة في نسخة debug فقط. في release يُحذف الفرع تلقائياً (R8) ولا تبقى البيانات في الـ APK. */
    fun login(email: String, password: String): Boolean =
        com.mimo.companion.BuildConfig.DEBUG && email.trim() == ADMIN_EMAIL && password == ADMIN_PASSWORD

    /** دخول عبر الخادم الوسيط (الإيميل وكلمة المرور أسرار على الخادم). */
    suspend fun loginRemote(email: String, password: String): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val base = com.mimo.companion.BuildConfig.PROXY_URL
        if (base.isBlank()) return@withContext false
        try {
            val conn = (java.net.URL(base.trimEnd('/') + "/admin/login").openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"; doOutput = true; connectTimeout = 15_000; readTimeout = 20_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                outputStream.use { it.write(org.json.JSONObject().put("email", email).put("password", password).toString().toByteArray()) }
            }
            val ok = conn.responseCode == 200
            conn.disconnect(); ok
        } catch (e: Exception) { false }
    }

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
