package com.lamps.sdk.taku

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

internal class TakuSdkProvider : ISdkProvider {
    override val name: String = SdkChannel.TAKU.name

    override fun supports(channel: ChannelInfoResponse): Boolean {
        return SdkChannel.TAKU.matches(channel.channelName)
    }

    override fun shouldInitInternally(config: SdkConfig): Boolean = config.initTakuSdk

    override fun isInitialized(): Boolean = TakuSdkManager.isInitialized()

    override fun initSdk(
        application: Application,
        channel: ChannelInfoResponse,
        callback: SdkInitCallback
    ) {
        TakuSdkManager.initSdk(
            application,
            channel.channelAppId,
            channel.channelAppKey,
            callback
        )
    }

    override fun loadReward(
        activity: Activity,
        slot: RewardSlotResponse,
        requestId: String,
        callback: RewardAdSdkLoadCallback
    ) {
        TakuSdkManager.loadReward(activity, slot.slotId, callback)
    }

    override fun showReward(
        activity: Activity,
        ad: RewardVideoAd,
        callback: RewardAdShowCallback
    ) {
        val rewardAd = ad as? TakuRewardVideoAd
        if (rewardAd == null) {
            callback.onAdShowFailed(
                RewardAdErrorCode.PROVIDER_ERROR,
                "Taku reward ad data is invalid"
            )
            return
        }
        TakuSdkManager.showReward(activity, rewardAd, callback)
    }
}
