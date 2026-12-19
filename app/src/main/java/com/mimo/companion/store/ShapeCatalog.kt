package com.mimo.companion.store

object ShapeCatalog {
    val all: List<MimoShape> = listOf(
        MimoShape("s01", "الكلاسيكي", "😊", UnlockType.FREE, rarity = Rarity.COMMON),
        MimoShape("s02", "الغمزة", "😄", UnlockType.AD_1, rarity = Rarity.COMMON),
        MimoShape("s03", "المندهش", "🙂", UnlockType.AD_1, rarity = Rarity.COMMON),
        MimoShape("s04", "الماكر", "😲", UnlockType.AD_2, rarity = Rarity.COMMON),
        MimoShape("s05", "الحزين", "🤔", UnlockType.AD_2, rarity = Rarity.COMMON),
        MimoShape("s06", "النعسان", "😴", UnlockType.AD_3, rarity = Rarity.RARE),
        MimoShape("s07", "المشاكس", "😢", UnlockType.AD_3, rarity = Rarity.RARE),
        MimoShape("s08", "الضاحك", "😤", UnlockType.AD_4, rarity = Rarity.RARE),
        MimoShape("s09", "المبتسم", "🤩", UnlockType.AD_5, rarity = Rarity.EPIC),
        MimoShape("s10", "الغاضب", "👑", UnlockType.POINTS, pointsCost = 50, rarity = Rarity.RARE),
        MimoShape("s11", "المتفاجئ", "⭐", UnlockType.MIXED, pointsCost = 30, adsRequired = 1, rarity = Rarity.RARE),
        MimoShape("s12", "المتأمل", "🥰", UnlockType.MIXED, pointsCost = 50, adsRequired = 2, rarity = Rarity.RARE),
        MimoShape("s13", "المحتار", "⚡", UnlockType.MIXED, pointsCost = 80, adsRequired = 3, rarity = Rarity.EPIC),
        MimoShape("s14", "الضحكة الكبيرة", "🚀", UnlockType.MIXED, pointsCost = 120, adsRequired = 5, rarity = Rarity.EPIC),
        MimoShape("s15", "القلق", "🏆", UnlockType.POINTS, pointsCost = 200, rarity = Rarity.LEGENDARY),
        MimoShape("s16", "الكوول", "🌙", UnlockType.AD_1, rarity = Rarity.COMMON),
        MimoShape("s17", "العاشق", "☀️", UnlockType.AD_2, rarity = Rarity.COMMON),
        MimoShape("s18", "المتعرّق", "❄️", UnlockType.AD_3, rarity = Rarity.RARE),
        MimoShape("s19", "المتثائب", "🌸", UnlockType.AD_4, rarity = Rarity.RARE),
        MimoShape("s20", "نجم الشاشة", "🌟", UnlockType.MIXED, pointsCost = 300, adsRequired = 5, rarity = Rarity.LEGENDARY),
    )

    fun byId(id: String) = all.find { it.id == id }
}
