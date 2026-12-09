package com.lamps.sdk.config

import com.lamps.sdk.core.CoreNightModeProvider
import com.lamps.sdk.core.CoreOaidProvider
import com.lamps.sdk.core.NightModeProvider
import com.lamps.sdk.core.OaidProvider
import com.lamps.sdk.reward.RewardAdProvider

/**
 * SDK 初始化配置。
 *
 * [appId] 必填；OAID / 日夜间 provider 可选。
 * [Builder.setUserPortraits] 用户画像；请求 config 时有值才传。
 * [Builder.setDebug] 只控制日志。
 */
class LampsConfig private constructor(
    val appId: String,
    val oaidProvider: OaidProvider?,
    val nightModeProvider: NightModeProvider?,
    val debug: Boolean,
    val customData: Map<String, String>,
    val userPortraits: List<String>,
    val initPangleSdk: Boolean,
    val initYlhSdk: Boolean,
    val initNoahSdk: Boolean,
    val initTakuSdk: Boolean,
    val rewardAdProvider: RewardAdProvider?
) {
    internal fun toSdkConfig(): SdkConfig = SdkConfig(
        appId = appId,
        oaidProvider = oaidProvider?.let { CoreOaidProvider { it.getOaid() } },
        nightModeProvider = nightModeProvider?.let {
            CoreNightModeProvider { it.getNightMode() == NightMode.NIGHT }
        },
        debug = debug,
        customData = HashMap(customData),
        initPangleSdk = initPangleSdk,
        initYlhSdk = initYlhSdk,
        initNoahSdk = initNoahSdk,
        initTakuSdk = initTakuSdk,
        userPortraits = ArrayList(userPortraits),
        rewardAdProvider = rewardAdProvider
    )

    class Builder {
        private var appId: String = ""
        private var oaidProvider: OaidProvider? = null
        private var nightModeProvider: NightModeProvider? = null
        private var debug: Boolean = false
        private var customData: Map<String, String> = emptyMap()
        private var userPortraits: List<String> = emptyList()
        private var needInitPangleSdk: Boolean = true
        private var needInitYlhSdk: Boolean = true
        private var needInitNoahSdk: Boolean = true
        private var needInitTakuSdk: Boolean = true
        private var rewardAdProvider: RewardAdProvider? = null

        fun appId(appId: String) = apply { this.appId = appId }

        fun setOaidProvider(provider: OaidProvider) = apply { oaidProvider = provider }

        fun setNightModeProvider(provider: NightModeProvider) = apply {
            nightModeProvider = provider
        }

        fun setDebug(debug: Boolean) = apply { this.debug = debug }

        fun setCustomData(data: Map<String, String>) = apply {
            customData = HashMap(data)
        }

        fun setUserPortraits(portraits: List<String>?) = apply {
            userPortraits = portraits.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        }

        fun setLampsInitPangleSdk(enable: Boolean) = apply { needInitPangleSdk = enable }

        fun setLampsInitYlhSdk(enable: Boolean) = apply { needInitYlhSdk = enable }

        fun setLampsInitNoahSdk(enable: Boolean) = apply { needInitNoahSdk = enable }

        fun setLampsInitTakuSdk(enable: Boolean) = apply { needInitTakuSdk = enable }

        fun setRewardAdProvider(provider: RewardAdProvider) = apply {
            rewardAdProvider = provider
        }

        fun build(): LampsConfig = LampsConfig(
            appId = appId.trim(),
            oaidProvider = oaidProvider,
            nightModeProvider = nightModeProvider,
            debug = debug,
            customData = HashMap(customData),
            userPortraits = ArrayList(userPortraits),
            initPangleSdk = needInitPangleSdk,
            initYlhSdk = needInitYlhSdk,
            initNoahSdk = needInitNoahSdk,
            initTakuSdk = needInitTakuSdk,
            rewardAdProvider = rewardAdProvider
        )
    }
}
