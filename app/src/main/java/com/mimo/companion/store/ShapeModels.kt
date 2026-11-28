package com.mimo.companion.store

enum class UnlockType { FREE, AD_1, AD_2, AD_3, AD_4, AD_5, POINTS, MIXED }
enum class ShapeRarity(val labelAr: String) {
    COMMON("عادي"), RARE("نادر"), EPIC("ملحمي"), LEGENDARY("أسطوري")
}

data class MimoShape(
    val id: String,
    val nameAr: String,
    val emoji: String,
    val unlockType: UnlockType,
    val pointsCost: Int = 0,
    val adsRequired: Int = 0,
    val rarity: ShapeRarity = ShapeRarity.COMMON
) {
    val isFree get() = unlockType == UnlockType.FREE
    val needsAds get() = unlockType.name.startsWith("AD_") || unlockType == UnlockType.MIXED
    val canUsePoints get() = unlockType == UnlockType.POINTS || unlockType == UnlockType.MIXED
    val adCount get() = when (unlockType) {
        UnlockType.AD_1 -> 1; UnlockType.AD_2 -> 2; UnlockType.AD_3 -> 3
        UnlockType.AD_4 -> 4; UnlockType.AD_5 -> 5
        UnlockType.MIXED -> adsRequired
        else -> 0
    }
}

data class ShapeOwnership(val shapeId: String, val adsWatched: Int, val owned: Boolean)
