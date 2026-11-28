package com.mimo.companion.points

import android.content.Context

class PointsStore(context: Context) {
    private val prefs = context.getSharedPreferences("mimo_points", Context.MODE_PRIVATE)

    fun getBalance(): Int = prefs.getInt("balance", 0)
    fun setBalance(v: Int) = prefs.edit().putInt("balance", v).apply()

    fun isWelcomeGiven(): Boolean = prefs.getBoolean("welcome_given", false)
    fun setWelcomeGiven() = prefs.edit().putBoolean("welcome_given", true).apply()

    fun isAdIdUsed(adId: String): Boolean =
        prefs.getStringSet("used_ads", emptySet())?.contains(adId) == true

    fun markAdIdUsed(adId: String) {
        val set = prefs.getStringSet("used_ads", emptySet())?.toMutableSet() ?: mutableSetOf()
        set.add(adId)
        prefs.edit().putStringSet("used_ads", set).apply()
    }

    fun appendTransaction(tx: PointsTransaction) {
        val existing = prefs.getString("txns", "") ?: ""
        val line = "${tx.type.name}|${tx.amount}|${tx.balanceAfter}|${tx.note}|${tx.timestamp}"
        val updated = if (existing.isBlank()) line else "$existing\n$line"
        prefs.edit().putString("txns", updated).apply()
    }

    fun getTransactions(): List<PointsTransaction> {
        val raw = prefs.getString("txns", "") ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 5) return@mapNotNull null
            runCatching {
                PointsTransaction(TransactionType.valueOf(p[0]), p[1].toInt(), p[2].toInt(), p[3], p[4].toLong())
            }.getOrNull()
        }
    }
}
