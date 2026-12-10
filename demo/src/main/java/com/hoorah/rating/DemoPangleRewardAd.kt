package com.hoorah.rating

import android.app.Activity
import android.os.Bundle
import com.bytedance.sdk.openadsdk.AdSlot
import com.bytedance.sdk.openadsdk.TTAdLoadType
import com.bytedance.sdk.openadsdk.TTAdNative
import com.bytedance.sdk.openadsdk.TTAdSdk
import com.bytedance.sdk.openadsdk.TTRewardVideoAd
import com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback
import com.lamps.sdk.data.sdk.channel.RewardVideoAd
import com.lamps.sdk.data.sdk.reward.RewardAdErrorCode
import com.lamps.sdk.reward.RewardAdInfo
import com.lamps.sdk.reward.RewardAdShowCallback

internal class DemoPangleRewardAd(
    private val slotId: String = DEFAULT_SLOT_ID,
) : RewardVideoAd() {
    private var rewardAd: TTRewardVideoAd? = null
    private var loadGeneration = 0

    override fun loadAD(callback: RewardAdSdkLoadCallback) {
        val generation = ++loadGeneration
        rewardAd = null
        val slot = AdSlot.Builder()
            .setCodeId(slotId)
            .setAdLoadType(TTAdLoadType.LOAD)
            .build()
        TTAdSdk.getAdManager().createAdNative(DemoApplication.instance).loadRewardVideoAd(
            slot,
            object : TTAdNative.RewardVideoAdListener {
                override fun onError(code: Int, message: String?) {
                    if (generation != loadGeneration) return
                    callback.onLoadFailed(code, message)
                }

                override fun onRewardVideoAdLoad(ad: TTRewardVideoAd?) {
                    if (generation != loadGeneration) return
                    if (ad == null) {
                        callback.onLoadFailed(
                            RewardAdErrorCode.PROVIDER_ERROR,
                            "Pangle returned no reward ad"
                        )
                        return
                    }
                    rewardAd = ad
                    callback.onLoadSuccess(this@DemoPangleRewardAd)
                }

                @Deprecated("Deprecated in Java")
                override fun onRewardVideoCached() = Unit

                override fun onRewardVideoCached(ad: TTRewardVideoAd?) = Unit
            }
        )
    }

    override fun showAD(activity: Activity, callback: RewardAdShowCallback) {
        val ad = rewardAd
        if (ad == null) {
            callback.onAdShowFailed(RewardAdErrorCode.AD_NOT_LOADED, "Pangle reward ad is not loaded")
            return
        }

        ad.setRewardAdInteractionListener(object : TTRewardVideoAd.RewardAdInteractionListener {
            override fun onAdShow() = callback.onAdShown()
            override fun onAdVideoBarClick() = callback.onAdClicked()
            override fun onAdClose() = callback.onAdClosed()

            override fun onVideoError() =
                callback.onAdShowFailed(RewardAdErrorCode.PROVIDER_ERROR, "Pangle video playback failed")

            override fun onRewardArrived(isRewardValid: Boolean, rewardType: Int, extraInfo: Bundle?) {
                if (isRewardValid) callback.onAdRewarded()
            }

            override fun onVideoComplete() = Unit

            override fun onSkippedVideo() = Unit

            @Deprecated("Deprecated in Java")
            override fun onRewardVerify(
                rewardVerify: Boolean,
                rewardAmount: Int,
                rewardName: String?,
                errorCode: Int,
                errorMessage: String?
            ) = Unit
        })
        ad.showRewardVideoAd(activity)
    }

    override fun getAdInfo(): RewardAdInfo? {
        val extra = rewardAd?.mediaExtraInfo ?: return null
        for (key in listOf("price", "ecpm", "eCPM")) {
            val ecpm = extra[key]?.toString()?.toDoubleOrNull() ?: continue
            if (ecpm.isFinite() && ecpm > 0.0) return RewardAdInfo(ecpm)
        }
        return null
    }

    override fun release() {
        loadGeneration++
        rewardAd = null
    }

    companion object {
        const val DEFAULT_SLOT_ID = "991428425"
    }
}
