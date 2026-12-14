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
 * عميل AI — يدعم سياق المحادثة الكاملة (تاريخ الرسائل).
 * متوافق مع OpenAI API ومع أي API متوافق معها.
 */
object AiClient {

    private const val OPENAI_URL = "https://api.openai.com/v1/chat/completions"
    private const val MODEL      = "gpt-4o-mini"

    /**
     * محادثة مع سياق كامل — ترسل تاريخ الرسائل لأن Mimo يتذكر
     */
    suspend fun companionChat(
        ctx: Context,
        userMessage: String,
        systemPrompt: String,
        history: List<ChatMessage> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {

        val key = AiKeyManager.activeKey(ctx)
        if (key.isBlank()) return@withContext Result.failure(
            Exception("no_key")
        )
        if (!AiKeyManager.canUse(ctx)) return@withContext Result.failure(
            Exception("limit_reached:${AiKeyManager.FREE_DAILY_LIMIT}")
        )

        try {
            val messages = JSONArray().apply {
                // System prompt
                put(JSONObject().apply { put("role","system"); put("content", systemPrompt) })
                // تاريخ المحادثة (آخر 10 رسائل فقط لتوفير tokens)
                history.takeLast(10).forEach { msg ->
                    put(JSONObject().apply { put("role", msg.role); put("content", msg.content) })
                }
                // الرسالة الجديدة
                put(JSONObject().apply { put("role","user"); put("content", userMessage) })
            }

            val body = JSONObject().apply {
                put("model", MODEL)
                put("max_tokens", 200)
                put("temperature", 0.85)   // دفء وطبيعية
                put("messages", messages)
            }

            val conn = (URL(OPENAI_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connectTimeout = 15_000
                readTimeout    = 25_000
                doOutput = true
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }

            val code = conn.responseCode
            val text = if (code == 200)
                conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            else
                conn.errorStream?.bufferedReader()?.readText() ?: "HTTP $code"

            conn.disconnect()

            if (code != 200) return@withContext Result.failure(Exception("api_error:$code"))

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

    /** استخدام بسيط بدون تاريخ (للاختبار والإشعارات) */
    suspend fun chat(
        ctx: Context,
        userMessage: String,
        systemPrompt: String = "أنت Mimo، مرافق رقمي عاطفي يتحدث العربية. ردودك دافئة وقصيرة."
    ): Result<String> = companionChat(ctx, userMessage, systemPrompt)
}
