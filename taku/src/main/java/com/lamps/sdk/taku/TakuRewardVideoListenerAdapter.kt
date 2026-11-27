package com.lamps.sdk.taku

import com.anythink.core.api.ATAdInfo
import com.anythink.core.api.AdError
import com.anythink.rewardvideo.api.ATRewardVideoListener

internal open class TakuRewardVideoListenerAdapter : ATRewardVideoListener {
    override fun onRewardedVideoAdLoaded() = Unit

    override fun onRewardedVideoAdFailed(error: AdError?) = Unit

    override fun onRewardedVideoAdPlayStart(atAdInfo: ATAdInfo?) = Unit

    override fun onRewardedVideoAdPlayEnd(atAdInfo: ATAdInfo?) = Unit

    override fun onRewardedVideoAdPlayFailed(error: AdError?, atAdInfo: ATAdInfo?) = Unit

    override fun onReward(atAdInfo: ATAdInfo?) = Unit

    override fun onRewardedVideoAdClosed(atAdInfo: ATAdInfo?) = Unit

    override fun onRewardedVideoAdPlayClicked(atAdInfo: ATAdInfo?) = Unit
}
