package com.lamps.sdk.config

import android.content.Context
import com.lamps.sdk.core.CoreNightModeProvider
import com.lamps.sdk.core.CoreOaidProvider
import com.lamps.sdk.core.SdkUser
import com.lamps.sdk.core.SdkUserStore
import com.lamps.sdk.data.init.AppInitResponse
import com.lamps.sdk.reward.RewardAdProvider

/**
 * Core-side configuration snapshot. The public builder lives in the sdk module.
 */
class SdkConfig(
    val appId: String,
    val oaidProvider: CoreOaidProvider?,
    val nightModeProvider: CoreNightModeProvider?,
    val debug: Boolean,
    val customData: Map<String, String>,
    val initPangleSdk: Boolean,
    val initYlhSdk: Boolean,
    val initNoahSdk: Boolean,
    val initTakuSdk: Boolean,
    userPortraits: List<String> = emptyList(),
    val rewardAdProvider: RewardAdProvider? = null
) {
    @Volatile
    var userPortraits: List<String> = ArrayList(userPortraits)
        private set

    @Volatile
    internal var applicationContext: Context? = null

    @Volatile
    internal var appInitData: AppInitResponse? = null

    fun resolveOaid(): String {
        return runCatching { oaidProvider?.getOaid()?.trim().orEmpty() }.getOrDefault("")
    }

    fun resolveIsNight(): Boolean {
        return runCatching { nightModeProvider?.isNight() == true }.getOrDefault(false)
    }

    fun resolveNightModeLabel(): String {
        val provider = nightModeProvider ?: return ""
        return runCatching {
            if (provider.isNight()) "NIGHT" else "DAY"
        }.getOrDefault("")
    }

    companion object {
        @Volatile
        private var instance: SdkConfig? = null

        @JvmStatic
        val current: SdkConfig?
            get() = instance

        internal fun currentUser(): SdkUser? = SdkUserStore.current()

        internal fun init(context: Context, config: SdkConfig) {
            config.applicationContext = context.applicationContext
            instance = config
        }

        /**
         * 激励视频加载超时，单位毫秒。
         * config 下发的 `adTimeoutTime` 为秒；缺失、非法或小于等于 0 时默认 2 秒。
         */
        @JvmStatic
        fun rewardAdLoadTimeoutMs(): Long {
            val seconds = current?.appInitData?.adTimeoutTime
            if (seconds == null || seconds <= 0.0 || !seconds.isFinite()) {
                return DEFAULT_REWARD_AD_LOAD_TIMEOUT_MS
            }
            val timeoutMs = (seconds * 1000.0).toLong()
            return if (timeoutMs > 0L) timeoutMs else DEFAULT_REWARD_AD_LOAD_TIMEOUT_MS
        }

        /** 仅更新 userPortraits，不重拉 config。 */
        internal fun updateUserPortraits(portraits: List<String>): Boolean {
            val current = instance ?: return false
            current.userPortraits = ArrayList(portraits)
            return true
        }

        const val DEFAULT_REWARD_AD_LOAD_TIMEOUT_MS = 2_000L
    }
}
