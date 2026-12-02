package com.mimo.companion.admin

import android.content.Context

/**
 * مخزن المفاتيح المجانية — يُدار من لوحة التحكم فقط.
 * المفاتيح تُوزَّع على المستخدمين عبر آلية خارجية (بريد، كود ترويجي).
 *
 * الهيكل: قائمة من المفاتيح النشطة + تاريخ الانتهاء (اختياري).
 */
data class AdminKey(
    val key: String,
    val label: String,        // ملاحظة Admin (مثل "مفتاح الاختبار")
    val expiresAt: Long = 0L  // 0 = لا ينتهي
)

object AdminKeyStore {

    private const val PREFS    = "mimo_admin_keys"
    private const val KEY_LIST = "keys_json"

    fun getAll(ctx: Context): List<AdminKey> {
        val json = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LIST, "[]") ?: "[]"
        return try {
            val arr = org.json.JSONArray(json)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                AdminKey(
                    key       = o.getString("key"),
                    label     = o.optString("label", ""),
                    expiresAt = o.optLong("expiresAt", 0L)
                )
            }
        } catch (e: Exception) { emptyList() }
    }

    fun add(ctx: Context, key: AdminKey) {
        val list = getAll(ctx).toMutableList()
        if (list.none { it.key == key.key }) {
            list.add(key)
            save(ctx, list)
        }
    }

    fun remove(ctx: Context, key: String) {
        save(ctx, getAll(ctx).filter { it.key != key })
    }

    private fun save(ctx: Context, list: List<AdminKey>) {
        val arr = org.json.JSONArray()
        list.forEach { k ->
            arr.put(org.json.JSONObject().apply {
                put("key", k.key)
                put("label", k.label)
                put("expiresAt", k.expiresAt)
            })
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LIST, arr.toString()).apply()
    }

    /** هل هذا المفتاح موجود في القائمة وساري؟ */
    fun isValid(ctx: Context, key: String): Boolean {
        val now = System.currentTimeMillis()
        return getAll(ctx).any {
            it.key == key && (it.expiresAt == 0L || it.expiresAt > now)
        }
    }
}
