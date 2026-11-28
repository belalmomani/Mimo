package com.mimo.companion.store

import android.content.Context

class ShapeStore(context: Context) {
    private val prefs = context.getSharedPreferences("mimo_store", Context.MODE_PRIVATE)

    fun isOwned(id: String): Boolean = prefs.getBoolean("owned_$id", false)
    fun setOwned(id: String) = prefs.edit().putBoolean("owned_$id", true).apply()

    fun getAdsWatched(id: String): Int = prefs.getInt("ads_$id", 0)
    fun incrementAds(id: String): Int {
        val n = getAdsWatched(id) + 1
        prefs.edit().putInt("ads_$id", n).apply()
        return n
    }

    fun isAdIdUsed(adId: String): Boolean =
        prefs.getStringSet("used_ad_ids", emptySet())?.contains(adId) == true

    fun markAdIdUsed(adId: String) {
        val set = prefs.getStringSet("used_ad_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        set.add(adId)
        prefs.edit().putStringSet("used_ad_ids", set).apply()
    }

    fun getActiveShapeId(): String = prefs.getString("active", "s01") ?: "s01"
    fun setActiveShapeId(id: String) = prefs.edit().putString("active", id).apply()

    fun getAllOwnerships(): List<ShapeOwnership> =
        ShapeCatalog.all.map { ShapeOwnership(it.id, getAdsWatched(it.id), isOwned(it.id)) }
}
