package com.mimo.companion.ai

import android.content.Context
import com.mimo.companion.companion.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * عميل AI متعدد المزودات (كلها متوافقة مع صيغة OpenAI):
 *  - مفتاح يبدأ بـ gsk_   → Groq (مجاني بسخاء)
 *  - مفتاح يبدأ بـ AIza   → Google Gemini (مجاني)
 *  - مفتاح يبدأ بـ sk-or- → OpenRouter
 *  - غير ذلك             → OpenAI
 *  - بلا مفتاح           → مزود مجاني بلا مفتاح (Pollinations) — جودة وتوفر غير مضمونين
 */
object AiClient {

    private data class Provider(val url: String, val model: String, val authHeader: Boolean)

    private fun providerFor(key: String): Provider = when {
        key.isBlank()            -> Provider("https://text.pollinations.ai/openai", "openai", false)
        key.startsWith("gsk_")   -> Provider("https://api.groq.com/openai/v1/chat/completions", "llama-3.1-8b-instant", true)
        key.startsWith("AIza")   -> Provider("https://generativelanguage.googleapis.com/v1beta/openai/chat/completions", "gemini-2.0-flash", true)
        key.startsWith("sk-or-") -> Provider("https://openrouter.ai/api/v1/chat/completions", "meta-llama/llama-3.1-8b-instruct:free", true)
        else                     -> Provider("https://api.openai.com/v1/chat/completions", "gpt-4o-mini", true)
    }

    suspend fun companionChat(
        ctx: Context,
        userMessage: String,
        systemPrompt: String,
        history: List<ChatMessage> = emptyList(),
        maxTokens: Int = 220,
        temperature: Double = 0.9
    ): Result<String> = withContext(Dispatchers.IO) {

        val key = AiKeyManager.activeKey(ctx)
        // لا مفتاح خاص بالمستخدم + خادم وسيط مضبوط => نستخدم الخادم (المفتاح عليه لا في التطبيق)
        if (AiKeyManager.getUserKey(ctx).isBlank() && com.mimo.companion.BuildConfig.PROXY_URL.isNotBlank())
            return@withContext viaProxy(ctx, userMessage, systemPrompt, history, maxTokens, temperature)
        if (!AiKeyManager.canUse(ctx)) return@withContext Result.failure(
            Exception("limit_reached:${AiKeyManager.FREE_DAILY_LIMIT}")
        )
        val provider = providerFor(key)

        try {
            val messages = JSONArray().apply {
                put(JSONObject().apply { put("role", "system"); put("content", systemPrompt) })
                history.takeLast(10).forEach { msg ->
                    put(JSONObject().apply { put("role", msg.role); put("content", msg.content) })
                }
                put(JSONObject().apply { put("role", "user"); put("content", userMessage) })
            }
            val body = JSONObject().apply {
                put("model", provider.model)
                put("max_tokens", maxTokens)
                put("temperature", temperature)
                put("messages", messages)
            }

            val conn = (URL(provider.url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                if (provider.authHeader) setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }

            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            conn.disconnect()

            if (code !in 200..299) return@withContext Result.failure(Exception("api_error:$code"))

            val reply = JSONObject(text)
                .getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
            if (reply.isBlank()) return@withContext Result.failure(Exception("empty_reply"))

            AiKeyManager.incrementUsage(ctx)
            Result.success(reply)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun installId(ctx: Context): String {
        val p = ctx.getSharedPreferences("mimo_ai_proxy", Context.MODE_PRIVATE)
        return p.getString("id", null) ?: java.util.UUID.randomUUID().toString().also { p.edit().putString("id", it).apply() }
    }

    private fun viaProxy(
        ctx: Context, userMessage: String, systemPrompt: String,
        history: List<ChatMessage>, maxTokens: Int, temperature: Double
    ): Result<String> = try {
        val messages = JSONArray().apply {
            put(JSONObject().apply { put("role", "system"); put("content", systemPrompt) })
            history.takeLast(10).forEach { put(JSONObject().apply { put("role", it.role); put("content", it.content) }) }
            put(JSONObject().apply { put("role", "user"); put("content", userMessage) })
        }
        val body = JSONObject().apply { put("messages", messages); put("max_tokens", maxTokens); put("temperature", temperature) }
        val conn = (URL(com.mimo.companion.BuildConfig.PROXY_URL.trimEnd('/') + "/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("X-Install-Id", installId(ctx))
            connectTimeout = 15_000; readTimeout = 30_000; doOutput = true
            outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
        conn.disconnect()
        when {
            code == 429 -> Result.failure(Exception("limit_reached:15"))
            code !in 200..299 -> Result.failure(Exception("api_error:$code"))
            else -> JSONObject(text).optString("reply").trim().let {
                if (it.isBlank()) Result.failure(Exception("empty_reply")) else Result.success(it)
            }
        }
    } catch (e: Exception) { Result.failure(e) }

    suspend fun chat(
        ctx: Context,
        userMessage: String,
        systemPrompt: String = "أنت Mimo، مرافق رقمي عاطفي يتحدث العربية. ردودك دافئة وقصيرة."
    ): Result<String> = companionChat(ctx, userMessage, systemPrompt)
}
