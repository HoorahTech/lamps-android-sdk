package com.lamps.sdk.reward

import com.lamps.sdk.data.sdk.channel.RewardVideoAd

fun interface RewardAdProvider {
    fun createRewardVideoAd(): RewardVideoAd
}
