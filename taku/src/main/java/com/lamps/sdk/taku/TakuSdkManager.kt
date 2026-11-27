package com.lamps.sdk.taku

import android.app.Activity
import android.app.Application
import com.anythink.core.api.ATSDK
import com.anythink.core.api.ATPrivacyConfig
import com.lamps.sdk.config.SdkConfig
import com.lamps.sdk.core.LampsErrorCode
import com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback
import com.lamps.sdk.data.sdk.channel.SdkInitCallback
import com.lamps.sdk.reward.RewardAdShowCallback
import com.lamps.sdk.utils.SdkLog

object TakuSdkManager {
    @Volatile
    private var initialized = false

    @Volatile
    private var initializing = false

    private val pendingCallbacks = ArrayList<SdkInitCallback>()

    fun isInitialized(): Boolean = initialized

    @Synchronized
    fun initSdk(
        application: Application,
        appId: String,
        appKey: String,
        callback: SdkInitCallback
    ) {
        if (SdkConfig.current?.initTakuSdk == false) {
            callback.success()
            return
        }
        if (isInitialized()) {
            callback.success()
            return
        }
        if (initializing) {
            pendingCallbacks.add(callback)
            return
        }
        if (appId.isBlank() || appKey.isBlank()) {
            // 其他渠道的初始化结果不应被 Taku 配置缺失拖垮：这里只放弃 Taku 自身，
            // 让整体初始化继续成功；Taku 广告位会因未初始化而加载失败并单独上报。
            SdkLog.w(
                "Taku SDK init skipped: appId or appKey is empty " +
                    "(appId=${appId.isNotBlank()}, appKey=${appKey.isNotBlank()})"
            )
            callback.success()
            return
        }
        initializing = true
        runCatching {
            ATSDK.setNetworkLogDebug(SdkConfig.current?.debug == true)
            pushOaid()
            // ATSDK.init 为同步初始化，重复调用只有第一次生效；start 用于国内 DAU 统计。
            ATSDK.init(application, appId, appKey)
            ATSDK.start()
            initialized = true
            initializing = false
            SdkLog.d("Taku SDK init success, version=${ATSDK.getSDKVersionName()}")
            callback.success()
            flushPendingCallbacks(success = true)
        }.onFailure { error ->
            initializing = false
            callback.fail(
                LampsErrorCode.TAKU_SDK_INIT_FAILED,
                error.message ?: "ATSDK init failed"
            )
            flushPendingCallbacks(
                success = false,
                code = LampsErrorCode.TAKU_SDK_INIT_FAILED,
                message = error.message ?: "ATSDK init failed"
            )
        }
    }

    internal fun loadReward(
        activity: Activity,
        slotId: String,
        callback: RewardAdSdkLoadCallback
    ) {
        if (!isInitialized()) {
            callback.onLoadFailed(
                LampsErrorCode.TAKU_SDK_INIT_FAILED,
                "ATSDK is not initialized"
            )
            return
        }
        TakuRewardVideoAd(activity, slotId).loadAD(callback)
    }

    internal fun showReward(
        activity: Activity,
        rewardAd: TakuRewardVideoAd,
        callback: RewardAdShowCallback
    ) {
        rewardAd.showAD(activity, callback)
    }

    @Synchronized
    private fun flushPendingCallbacks(
        success: Boolean,
        code: Int = 0,
        message: String? = null
    ) {
        val callbacks = pendingCallbacks.toList()
        pendingCallbacks.clear()
        callbacks.forEach { pending ->
            if (success) pending.success() else pending.fail(code, message)
        }
    }

    /** 宿主已通过 [SdkConfig.resolveOaid] 提供 OAID 时透传给 Taku，避免 SDK 自行读取。 */
    private fun pushOaid() {
        val oaid = SdkConfig.current?.resolveOaid().orEmpty()
        if (oaid.isBlank()) return
        ATSDK.setATPrivacyConfig(object : ATPrivacyConfig {
            override fun getDevGaid(): String = ""

            override fun getDevImei(): String = ""

            override fun getDevOaid(): String = oaid
        })
    }
}
