package com.lamps.sdk.data.sdk.channel

import android.app.Activity
import com.lamps.sdk.reward.RewardAdInfo
import com.lamps.sdk.reward.RewardAdShowCallback

abstract class RewardVideoAd {
    abstract fun getAdInfo(): RewardAdInfo?
    abstract fun loadAD(callback: RewardAdSdkLoadCallback)
    abstract fun showAD(activity: Activity, callback: RewardAdShowCallback)
    abstract fun release()
}

interface RewardAdSdkLoadCallback {
    fun onLoadSuccess(ad: RewardVideoAd)

    fun onLoadFailed(code: Int, message: String?, ad: RewardVideoAd? = null)
}
