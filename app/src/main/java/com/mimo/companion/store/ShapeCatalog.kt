package com.mimo.companion.store

object ShapeCatalog {
    val all: List<MimoShape> = listOf(
        MimoShape("s01","الكلاسيكي","🟣",UnlockType.FREE,rarity=ShapeRarity.COMMON),
        MimoShape("s02","الوردي","🌸",UnlockType.AD_1,rarity=ShapeRarity.COMMON),
        MimoShape("s03","السماوي","🩵",UnlockType.AD_1,rarity=ShapeRarity.COMMON),
        MimoShape("s04","الأخضر","🌿",UnlockType.AD_2,rarity=ShapeRarity.COMMON),
        MimoShape("s05","البرتقالي","🧡",UnlockType.AD_2,rarity=ShapeRarity.COMMON),
        MimoShape("s06","الأحمر","❤️",UnlockType.AD_3,rarity=ShapeRarity.RARE),
        MimoShape("s07","الأصفر","⭐",UnlockType.AD_3,rarity=ShapeRarity.RARE),
        MimoShape("s08","الفضي","🩶",UnlockType.AD_4,rarity=ShapeRarity.RARE),
        MimoShape("s09","الذهبي","🌟",UnlockType.AD_5,rarity=ShapeRarity.EPIC),
        MimoShape("s10","الكريستال","💎",UnlockType.POINTS,pointsCost=50,rarity=ShapeRarity.RARE),
        MimoShape("s11","القمر","🌙",UnlockType.MIXED,pointsCost=30,adsRequired=1,rarity=ShapeRarity.RARE),
        MimoShape("s12","النجمة","✨",UnlockType.MIXED,pointsCost=50,adsRequired=2,rarity=ShapeRarity.EPIC),
        MimoShape("s13","الشمس","☀️",UnlockType.MIXED,pointsCost=80,adsRequired=3,rarity=ShapeRarity.EPIC),
        MimoShape("s14","الكون","🌌",UnlockType.MIXED,pointsCost=120,adsRequired=5,rarity=ShapeRarity.EPIC),
        MimoShape("s15","الماسة","💠",UnlockType.POINTS,pointsCost=200,rarity=ShapeRarity.EPIC),
        MimoShape("s16","الغابة","🌲",UnlockType.AD_1,rarity=ShapeRarity.COMMON),
        MimoShape("s17","البحر","🌊",UnlockType.AD_2,rarity=ShapeRarity.COMMON),
        MimoShape("s18","الجليد","❄️",UnlockType.AD_3,rarity=ShapeRarity.RARE),
        MimoShape("s19","النار","🔥",UnlockType.AD_4,rarity=ShapeRarity.EPIC),
        MimoShape("s20","الأسطوري","👑",UnlockType.MIXED,pointsCost=300,adsRequired=5,rarity=ShapeRarity.LEGENDARY)
    )

    fun byId(id: String): MimoShape? = all.find { it.id == id }
}
