package com.mimo.companion.points

enum class TransactionType(val labelAr: String) {
    AD_REWARD("مكافأة إعلان"),
    WELCOME_BONUS("مكافأة ترحيبية"),
    SHAPE_UNLOCK("فتح شكل"),
    MANUAL_CREDIT("إضافة يدوية"),
    PURCHASE("شراء نقاط")
}

data class PointsTransaction(
    val type: TransactionType,
    val amount: Int,
    val balanceAfter: Int,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
