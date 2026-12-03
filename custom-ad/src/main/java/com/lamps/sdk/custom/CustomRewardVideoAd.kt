package com.lamps.sdk.custom

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback
import com.lamps.sdk.data.sdk.channel.RewardVideoAd
import com.lamps.sdk.data.sdk.reward.RewardAdErrorCode
import com.lamps.sdk.reward.RewardAdInfo
import com.lamps.sdk.reward.RewardAdShowCallback

internal class CustomRewardVideoAd(private val sourceAd: RewardVideoAd) : RewardVideoAd() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var loadedAd: RewardVideoAd? = null
    private var loadCallback: RewardAdSdkLoadCallback? = null
    private var showCallback: RewardAdShowCallback? = null
    private var loadStarted = false
    private var loadFinished = false
    private var showStarted = false
    private var shown = false
    private var rewarded = false
    private var showFinished = false
    private var released = false

    @Volatile
    private var adInfo: RewardAdInfo? = null

    private val timeout = Runnable {
        finishLoadFailed(RewardAdErrorCode.LOAD_TIMEOUT, "custom reward ad load timed out")
    }

    override fun getAdInfo(): RewardAdInfo? = adInfo

    override fun loadAD(callback: RewardAdSdkLoadCallback) {
        if (loadStarted || released) {
            callback.onLoadFailed(
                RewardAdErrorCode.FLOW_IN_PROGRESS,
                "custom reward ad cannot be loaded again",
                this
            )
            return
        }
        loadStarted = true
        loadCallback = callback
        mainHandler.postDelayed(timeout, LOAD_TIMEOUT_MS)
        runCatching {
            sourceAd.loadAD(object : RewardAdSdkLoadCallback {
                override fun onLoadSuccess(ad: RewardVideoAd) {
                    runOnMain {
                        if (loadFinished || released) {
                            releaseUnexpectedAd(ad)
                            return@runOnMain
                        }
                        loadedAd = ad
                        adInfo = readAdInfo(ad)
                        finishLoad { it.onLoadSuccess(this@CustomRewardVideoAd) }
                    }
                }

                override fun onLoadFailed(code: Int, message: String?, ad: RewardVideoAd?) {
                    runOnMain {
                        if (loadFinished || released) {
                            ad?.let(::releaseUnexpectedAd)
                            return@runOnMain
                        }
                        loadedAd = ad
                        finishLoadFailed(code, message)
                    }
                }
            })
        }.onFailure { error ->
            finishLoadFailed(RewardAdErrorCode.PROVIDER_ERROR, error.message)
        }
    }

    override fun showAD(activity: Activity, callback: RewardAdShowCallback) {
        val ad = loadedAd
        if (released || ad == null || showStarted) {
            callback.onAdShowFailed(
                RewardAdErrorCode.AD_NOT_LOADED,
                "custom reward ad is unavailable"
            )
            return
        }
        showStarted = true
        showCallback = callback
        runCatching {
            ad.showAD(activity, object : RewardAdShowCallback {
                override fun onAdShown() {
                    runOnMain {
                        if (released || showFinished || shown) return@runOnMain
                        shown = true
                        showCallback?.onAdShown()
                    }
                }

                override fun onAdRewarded() {
                    runOnMain {
                        if (released || showFinished || rewarded) return@runOnMain
                        rewarded = true
                        showCallback?.onAdRewarded()
                    }
                }

                override fun onAdClosed() {
                    runOnMain {
                        if (released || showFinished) return@runOnMain
                        showFinished = true
                        val current = showCallback
                        showCallback = null
                        current?.onAdClosed()
                    }
                }

                override fun onAdClicked() {
                    runOnMain {
                        if (released || showFinished) return@runOnMain
                        showCallback?.onAdClicked()
                    }
                }

                override fun onAdShowFailed(code: Int, message: String?) {
                    runOnMain { finishShowFailed(code, message) }
                }
            })
        }.onFailure { error ->
            finishShowFailed(RewardAdErrorCode.PROVIDER_ERROR, error.message)
        }
    }

    override fun release() {
        runOnMain {
            if (released) return@runOnMain
            released = true
            mainHandler.removeCallbacks(timeout)
            loadCallback = null
            showCallback = null
            runCatching { sourceAd.release() }
            loadedAd?.takeIf { it !== sourceAd }?.let { ad -> runCatching { ad.release() } }
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun finishLoad(notify: (RewardAdSdkLoadCallback) -> Unit) {
        if (loadFinished || released) return
        loadFinished = true
        mainHandler.removeCallbacks(timeout)
        val current = loadCallback
        loadCallback = null
        current?.let(notify)
    }

    private fun finishLoadFailed(code: Int, message: String?) {
        if (loadFinished || released) return
        adInfo = readAdInfo(loadedAd ?: sourceAd)
        finishLoad { it.onLoadFailed(code, message, this) }
    }

    private fun readAdInfo(ad: RewardVideoAd): RewardAdInfo? =
        runCatching { ad.getAdInfo() }.getOrNull()

    private fun finishShowFailed(code: Int, message: String?) {
        if (released || showFinished) return
        showFinished = true
        val current = showCallback
        showCallback = null
        current?.onAdShowFailed(code, message)
    }

    private fun releaseUnexpectedAd(ad: RewardVideoAd) {
        if (ad !== sourceAd && ad !== loadedAd) runCatching { ad.release() }
    }

    private companion object {
        const val LOAD_TIMEOUT_MS = 1_500L
    }
}
