package com.lamps.sdk.taku

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.anythink.core.api.ATAdInfo
import com.anythink.core.api.AdError
import com.anythink.rewardvideo.api.ATRewardVideoAd
import com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback
import com.lamps.sdk.data.sdk.channel.RewardVideoAd
import com.lamps.sdk.data.sdk.reward.RewardAdErrorCode
import com.lamps.sdk.reward.RewardAdInfo
import com.lamps.sdk.reward.RewardAdShowCallback
import com.lamps.sdk.utils.SdkLog
import java.util.concurrent.atomic.AtomicBoolean

internal class TakuRewardVideoAd(
    activity: Activity,
    slotId: String
) : RewardVideoAd() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val loadFinished = AtomicBoolean(false)
    private val rewardAd = ATRewardVideoAd(activity, slotId)

    @Volatile
    private var loadCallback: RewardAdSdkLoadCallback? = null

    @Volatile
    private var showCallback: RewardAdShowCallback? = null

    @Volatile
    private var latestAdInfo: ATAdInfo? = null

    private val timeout = Runnable {
        finishLoad {
            loadCallback?.onLoadFailed(
                RewardAdErrorCode.LOAD_TIMEOUT,
                "Taku reward ad load timed out",
                this@TakuRewardVideoAd
            )
        }
    }

    init {
        rewardAd.setAdListener(object : TakuRewardVideoListenerAdapter() {
            override fun onRewardedVideoAdLoaded() {
                runOnMain {
                    mainHandler.removeCallbacks(timeout)
                    finishLoad { loadCallback?.onLoadSuccess(this@TakuRewardVideoAd) }
                }
            }

            override fun onRewardedVideoAdFailed(error: AdError?) {
                runOnMain {
                    mainHandler.removeCallbacks(timeout)
                    finishLoad {
                        loadCallback?.onLoadFailed(
                            mapErrorCode(error),
                            error?.getFullErrorInfo() ?: "Taku reward ad load failed",
                            this@TakuRewardVideoAd
                        )
                    }
                }
            }

            override fun onRewardedVideoAdPlayStart(atAdInfo: ATAdInfo?) {
                runOnMain {
                    latestAdInfo = atAdInfo
                    logAdInfo("playStart", atAdInfo)
                    showCallback?.onAdShown()
                }
            }

            override fun onRewardedVideoAdPlayEnd(atAdInfo: ATAdInfo?) {
                runOnMain {
                    latestAdInfo = atAdInfo
                    logAdInfo("playEnd", atAdInfo)
                }
            }

            override fun onRewardedVideoAdPlayFailed(error: AdError?, atAdInfo: ATAdInfo?) {
                runOnMain {
                    latestAdInfo = atAdInfo
                    SdkLog.w("Taku reward ad play failed: ${error?.getFullErrorInfo().orEmpty()}")
                    val callback = showCallback
                    showCallback = null
                    callback?.onAdShowFailed(
                        RewardAdErrorCode.PROVIDER_ERROR,
                        error?.getFullErrorInfo() ?: "Taku reward ad play failed"
                    )
                }
            }

            override fun onReward(atAdInfo: ATAdInfo?) {
                runOnMain {
                    latestAdInfo = atAdInfo
                    logAdInfo("reward", atAdInfo)
                    showCallback?.onAdRewarded()
                }
            }

            override fun onRewardedVideoAdClosed(atAdInfo: ATAdInfo?) {
                runOnMain {
                    latestAdInfo = atAdInfo
                    logAdInfo("closed", atAdInfo)
                    val callback = showCallback
                    showCallback = null
                    callback?.onAdClosed()
                }
            }

            override fun onRewardedVideoAdPlayClicked(atAdInfo: ATAdInfo?) {
                runOnMain {
                    latestAdInfo = atAdInfo
                    logAdInfo("clicked", atAdInfo)
                    showCallback?.onAdClicked()
                }
            }
        })
    }

    override fun getAdInfo(): RewardAdInfo? {
        // 与其他渠道保持一致：eCPM 直接按「分」参与比价，不再乘 100。
        // Taku 会按广告源货币换算 eCPM，非人民币广告源不做二次换算，返回 null
        // 让上层回落到服务端下发的同口径 slot price。
        val adInfo = latestAdInfo ?: runCatching { rewardAd.checkValidAdCaches()?.firstOrNull() }.getOrNull()
        val ecpm = adInfo?.ecpm?.takeIf { it > 0.0 } ?: return null
        val currency = adInfo.currency.orEmpty()
        if (currency.isNotEmpty() && !currency.equals("CNY", ignoreCase = true) &&
            !currency.equals("RMB", ignoreCase = true)
        ) {
            SdkLog.w("Taku reward ecpm currency $currency is not CNY, fallback to slot price")
            return null
        }
        return RewardAdInfo(ecpm)
    }

    override fun loadAD(callback: RewardAdSdkLoadCallback) {
        loadCallback = callback
        showCallback = null
        loadFinished.set(false)
        mainHandler.postDelayed(timeout, LOAD_TIMEOUT_MS)
        rewardAd.load()
    }

    override fun showAD(activity: Activity, callback: RewardAdShowCallback) {
        if (!rewardAd.isAdReady) {
            callback.onAdShowFailed(
                RewardAdErrorCode.AD_NOT_LOADED,
                "Taku reward ad is not ready"
            )
            return
        }
        loadCallback = null
        showCallback = callback
        runCatching { rewardAd.show(activity) }.onFailure { error ->
            showCallback = null
            callback.onAdShowFailed(
                RewardAdErrorCode.PROVIDER_ERROR,
                error.message ?: "Taku reward ad show failed"
            )
        }
    }

    override fun release() {
        mainHandler.removeCallbacks(timeout)
        loadCallback = null
        showCallback = null
    }

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    private fun finishLoad(action: () -> Unit): Boolean {
        if (!loadFinished.compareAndSet(false, true)) return false
        action()
        loadCallback = null
        return true
    }

    private fun mapErrorCode(error: AdError?): Int {
        val code = error?.code?.toIntOrNull() ?: return RewardAdErrorCode.PROVIDER_ERROR
        // Taku 的 ErrorCode 与 RewardAdErrorCode 数值区间重叠（例如 2001/2002/2007
        // 在两边含义完全不同），除明确超时外统一归为 PROVIDER_ERROR，避免错误码误读。
        return when (code) {
            2001 -> RewardAdErrorCode.LOAD_TIMEOUT
            else -> RewardAdErrorCode.PROVIDER_ERROR
        }
    }

    private fun logAdInfo(event: String, adInfo: ATAdInfo?) {
        if (adInfo == null) return
        SdkLog.d(
            "Taku reward $event network=${adInfo.networkName.orEmpty()}, " +
                "ecpm=${adInfo.ecpm} ${adInfo.currency.orEmpty()}, " +
                "placement=${adInfo.networkPlacementId.orEmpty()}"
        )
    }

    private companion object {
        // 与其他渠道保持一致：一轮竞价内所有渠道必须在同一时间窗内给出结果。
        const val LOAD_TIMEOUT_MS = 1_500L
    }
}
