package com.mimo.companion.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * عميل بسيط لـ OpenAI-compatible API (يعمل مع OpenAI وGemini وغيرهم).
 * لا يعتمد على أي مكتبة خارجية — HTTP خالص.
 */
object AiClient {

    private const val OPENAI_URL = "https://api.openai.com/v1/chat/completions"
    private const val MODEL      = "gpt-4o-mini"   // اقتصادي وسريع

    /** إرسال رسالة والحصول على رد نصي */
    suspend fun chat(
        ctx: Context,
        userMessage: String,
        systemPrompt: String = "أنت Mimo، رفيق رقمي عائم ودود يتحدث العربية. ردودك قصيرة ومفيدة."
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = AiKeyManager.activeKey(ctx)
        if (key.isBlank()) return@withContext Result.failure(Exception("لا يوجد مفتاح AI"))
        if (!AiKeyManager.canUse(ctx)) return@withContext Result.failure(
            Exception("وصلت للحد اليومي المجاني (${AiKeyManager.FREE_DAILY_LIMIT} طلب). أضف مفتاحك الخاص للاستمرار.")
        )

        try {
            val body = JSONObject().apply {
                put("model", MODEL)
                put("max_tokens", 150)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role","system"); put("content", systemPrompt) })
                    put(JSONObject().apply { put("role","user");   put("content", userMessage)  })
                })
            }

            val conn = (URL(OPENAI_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 15_000
                readTimeout    = 20_000
                doOutput = true
                outputStream.use { it.write(body.toString().toByteArray()) }
            }

            val code = conn.responseCode
            val text = if (code == 200)
                conn.inputStream.bufferedReader().readText()
            else
                conn.errorStream?.bufferedReader()?.readText() ?: "HTTP $code"

            conn.disconnect()

            if (code != 200) return@withContext Result.failure(Exception("خطأ API: $code"))

            val reply = JSONObject(text)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()

            AiKeyManager.incrementUsage(ctx)
            Result.success(reply)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
