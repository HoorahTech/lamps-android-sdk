package com.lamps.sdk.custom

import android.app.Activity
import android.app.Application
import com.lamps.sdk.config.SdkConfig
import com.lamps.sdk.data.init.ChannelInfoResponse
import com.lamps.sdk.data.init.RewardSlotResponse
import com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback
import com.lamps.sdk.data.sdk.channel.RewardVideoAd
import com.lamps.sdk.data.sdk.channel.SdkChannel
import com.lamps.sdk.data.sdk.channel.SdkInitCallback
import com.lamps.sdk.data.sdk.provider.ISdkProvider
import com.lamps.sdk.data.sdk.reward.RewardAdErrorCode
import com.lamps.sdk.reward.RewardAdShowCallback

internal class CustomRewardSdkProvider : ISdkProvider {
    override val name: String = "CustomRewardSdkProvider"

    override fun supports(channel: ChannelInfoResponse): Boolean = SdkChannel.CUSTOM.matches(channel)

    override fun shouldInitInternally(config: SdkConfig): Boolean = false

    override fun isInitialized(): Boolean = true

    override fun initSdk(
        application: Application,
        channel: ChannelInfoResponse,
        callback: SdkInitCallback
    ) {
        callback.success()
    }

    override fun loadReward(
        activity: Activity,
        slot: RewardSlotResponse,
        requestId: String,
        callback: RewardAdSdkLoadCallback
    ) {
        val adProvider = SdkConfig.current?.rewardAdProvider ?: run {
            callback.onLoadFailed(
                RewardAdErrorCode.PROVIDER_NOT_FOUND,
                "RewardAdProvider is not configured"
            )
            return
        }
        CustomRewardVideoAd(adProvider.createRewardVideoAd()).loadAD(callback)
    }

    override fun showReward(
        activity: Activity,
        ad: RewardVideoAd,
        callback: RewardAdShowCallback
    ) {
        ad.showAD(activity, callback)
    }
}
