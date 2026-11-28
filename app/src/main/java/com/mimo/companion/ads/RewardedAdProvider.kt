package com.mimo.companion.ads

import android.app.Activity

interface RewardedAdProvider {
    val isReady: Boolean
    fun load()
    fun show(
        activity: Activity,
        onRewarded: (adId: String) -> Unit,
        onDismissed: () -> Unit,
        onFailed: (String) -> Unit
    )
}

/** مزود تجريبي — يمنح المكافأة فوراً لأغراض الاختبار */
class StubRewardedAdProvider : RewardedAdProvider {
    override val isReady = true
    override fun load() {}
    override fun show(activity: Activity, onRewarded: (String) -> Unit, onDismissed: () -> Unit, onFailed: (String) -> Unit) {
        onRewarded("stub_ad_${System.currentTimeMillis()}")
        onDismissed()
    }
}
