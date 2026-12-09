package com.lamps.sdk.core

import android.app.Activity
import android.content.Context
import android.net.Uri
import com.lamps.sdk.config.SdkConfig
import com.lamps.sdk.data.behavior.BehaviorTracker
import com.lamps.sdk.data.behavior.ForegroundClock
import com.lamps.sdk.data.init.AppInitDataLoader
import com.lamps.sdk.data.sdk.channel.SdkInitCallback
import com.lamps.sdk.data.sdk.init.SdkInitDispatcher
import com.lamps.sdk.data.sdk.reward.RewardAdErrorCode
import com.lamps.sdk.data.sdk.reward.SdkRewardDispatcher
import com.lamps.sdk.reward.LampsRewardAd
import com.lamps.sdk.reward.RewardAdLoadCallback
import com.lamps.sdk.reward.RewardAdShowCallback
import com.lamps.sdk.data.monitor.RewardMonitor
import com.lamps.sdk.utils.LampsApiHost
import com.lamps.sdk.utils.SdkLog
import com.lamps.sdk.utils.ThreadUtils
import com.lamps.sdk.utils.TrackSdk
import com.lamps.sdk.webview.CommonWebViewActivity
import com.lamps.sdk.webview.GameCenterPageOptions
import com.lamps.sdk.webview.GamePageOptions
import com.lamps.sdk.webview.GameWebViewActivity
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicReference

object SdkRuntime {
    private val runtime = AtomicReference<InitState>(InitState.Uninitialized)
    private val callbacks = CopyOnWriteArrayList<CoreInitCallback>()

    fun init(context: Context, config: SdkConfig): Boolean {
        if (runtime.get() != InitState.Uninitialized) {
            SdkLog.e("init failed: sdk has initialized:${runtime.get()}")
            return false
        }
        if (config.appId.isEmpty()) {
            SdkLog.e("init failed: appId is empty")
            return false
        }

        if (runtime.compareAndSet(InitState.Uninitialized, InitState.Initialized)) {
            SdkLog.e("init success")
            SdkConfig.init(context, config)
            LampsApiHost.restore(context.applicationContext)
            ForegroundClock.install(context)
            return true
        } else {
            SdkLog.e("init failed: sdk has initialized_v2:${runtime.get()}")
            return false
        }
    }


    fun registerTrackCallback(owner: Any, callback: CoreTrackCallback) {
        TrackSdk.addListener(owner, callback)
    }

    fun unregisterTrackCallback(owner: Any) {
        TrackSdk.removeListener(owner)
    }

    fun registerRewardMonitorCallback(owner: Any, callback: CoreRewardMonitorCallback) {
        RewardMonitor.addListener(owner, callback)
    }

    fun unregisterRewardMonitorCallback(owner: Any) {
        RewardMonitor.removeListener(owner)
    }

    fun registerBehaviorCallback(owner: Any, callback: CoreBehaviorCallback) {
        BehaviorTracker.addListener(owner, callback)
    }

    fun unregisterBehaviorCallback(owner: Any) {
        BehaviorTracker.removeListener(owner)
    }

    fun startAsync(callback: CoreInitCallback) {
        when (val state = runtime.get()) {
            InitState.Starting -> callbacks.add(callback)

            InitState.Ready -> ThreadUtils.runOnMain { callback.success() }

            InitState.Uninitialized -> ThreadUtils.runOnMain {
                callback.fail(
                    LampsErrorCode.NOT_INITIALIZED,
                    "call init() before start(), current state=$state"
                )
            }

            InitState.Initialized, is InitState.Failed -> {
                callbacks.add(callback)
                if (runtime.compareAndSet(state, InitState.Starting)) {
                    ThreadUtils.runOnWork { doStart() }
                }
            }
        }
    }

    /**
     * 对齐汇川 [com.noah.api.NoahSdk.checkInit]：
     * 已成功则立刻回调；进行中/尚未 start 则挂起等待结果；失败则立刻带回上次错误。
     */
    fun checkInit(callback: CoreInitCallback) {
        when (val state = runtime.get()) {
            InitState.Ready -> {
                callback.success()
            }

            is InitState.Failed -> {
                callback.fail(
                    state.code,
                    state.message ?: "call init() before start(), current state=$state"
                )
            }

            else -> {
                callbacks.add(callback)
            }
        }
    }

    fun isReady(): Boolean = runtime.get() == InitState.Ready

    fun updateUser(userId: String, nickname: String, avatar: String): Boolean {
        return SdkUserStore.update(userId, nickname, avatar)
    }

    fun clearUser() {
        SdkUserStore.clear()
    }

    /** 更新 userPortraits。未 init 返回 false；不重拉 config。 */
    fun updateUserPortraits(portraits: List<String>): Boolean {
        if (runtime.get() == InitState.Uninitialized) {
            SdkLog.e("updateConfig ignored: call init() first")
            return false
        }
        return SdkConfig.updateUserPortraits(portraits).also { ok ->
            if (!ok) SdkLog.e("updateConfig ignored: config is unavailable")
        }
    }

    fun loadReward(
        activity: Activity,
        callback: RewardAdLoadCallback,
        forwardSource: String = ""
    ) {
        if (!isReady()) {
            callback.onAdLoadFailed(
                RewardAdErrorCode.SDK_NOT_READY,
                "LampsSdk is not ready"
            )
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            callback.onAdLoadFailed(
                RewardAdErrorCode.ACTIVITY_NOT_FOUND,
                "Activity is unavailable"
            )
            return
        }
        val config = SdkConfig.current
        if (config == null) {
            callback.onAdLoadFailed(
                RewardAdErrorCode.SDK_NOT_READY,
                "LampsSdk config is unavailable"
            )
            return
        }
        SdkRewardDispatcher.loadReward(activity, config, callback, forwardSource)
    }

    fun showReward(activity: Activity, ad: LampsRewardAd, callback: RewardAdShowCallback) {
        if (!isReady()) {
            callback.onAdShowFailed(
                RewardAdErrorCode.SDK_NOT_READY,
                "LampsSdk is not ready"
            )
            return
        }
        if (activity.isFinishing || activity.isDestroyed) {
            callback.onAdShowFailed(
                RewardAdErrorCode.ACTIVITY_NOT_FOUND,
                "Activity is unavailable"
            )
            return
        }
        SdkRewardDispatcher.showReward(activity, ad, callback)
    }

    private fun doStart() {
        SdkInitMetrics.reset()
        SdkInitMetrics.start(METRIC_TOTAL, "Lamps SDK 总初始化")
        val config = SdkConfig.current
        if (config == null) {
            notifyFail(LampsErrorCode.NOT_INITIALIZED, "call init() before start()")
            return
        }
        SdkInitMetrics.start(METRIC_OAID, "读取 OAID")
        val oaid = runCatching { config.resolveOaid() }.getOrDefault("")
        SdkInitMetrics.end(
            METRIC_OAID,
            if (oaid.isEmpty()) SdkInitMetrics.RESULT_SKIPPED else SdkInitMetrics.RESULT_SUCCESS
        )
        val loadResult = AppInitDataLoader.load(config)
        if (!loadResult.hasData) {
            notifyFail(LampsErrorCode.APP_INIT_DATA_REQUEST_FAILED, "appInitData request failed")
            return
        }
        SdkInitDispatcher.initSdk(config, object : SdkInitCallback {
            override fun success() {
                notifySuccess()
            }

            override fun fail(code: Int, message: String?) {
                notifyFail(code, message)
            }
        })
    }


    private fun notifySuccess() {
        SdkInitMetrics.end(METRIC_TOTAL, SdkInitMetrics.RESULT_SUCCESS)
        runtime.set(InitState.Ready)
        deliver { it.success() }
    }

    private fun notifyFail(code: Int = 0, message: String? = null) {
        SdkInitMetrics.end(METRIC_TOTAL, SdkInitMetrics.RESULT_FAILED)
        runtime.set(InitState.Failed(code = code, message = message))
        deliver { it.fail(code, message) }
    }

    private fun deliver(block: (CoreInitCallback) -> Unit) {
        val pending = callbacks.toList()
        callbacks.clear()
        ThreadUtils.runOnMain {
            pending.forEach { callback ->
                try {
                    block(callback)
                } catch (t: Throwable) {
                    SdkLog.w("callback threw: ${t.message}", t)
                }
            }
        }
    }


    @JvmOverloads
    fun navigateToGameCenter(
        context: Context,
        options: GameCenterPageOptions = GameCenterPageOptions(),
    ) {
        val url = getGameCenterUrl(options.encodedQuery)
        if (url == null) {
            SdkLog.e("navigateToGameCenter failed: gameCenterPage is empty")
            BehaviorTracker.centerOpenFailed(
                LampsErrorCode.PAGE_URL_EMPTY,
                "gameCenterPage is empty",
                options.trackCustomData.orEmpty(),
            )
            return
        }
        context.startActivity(
            CommonWebViewActivity.buildIntent(
                context = context,
                url = url,
                pageOptions = options,
            )
        )
    }

    @JvmOverloads
    fun navigateToGame(
        context: Context,
        options: GamePageOptions = GamePageOptions(),
    ) {
        val id = options.gameId.trim()
        val trackCustomData = options.trackCustomData.orEmpty()
        val template = SdkConfig.current?.appInitData?.gamePlayPageTemplate
            ?.takeIf { it.isNotBlank() }
        if (template == null) {
            SdkLog.e("navigateToGame failed: gamePlayPageTemplate is empty")
            BehaviorTracker.gameOpenFailed(
                id,
                LampsErrorCode.PAGE_URL_EMPTY,
                "gamePlayPageTemplate is empty",
                trackCustomData,
            )
            return
        }
        if (isBlankGameId(id)) {
            SdkLog.e("navigateToGame failed: gameId is empty")
            BehaviorTracker.gameOpenFailed(id, LampsErrorCode.GAME_ID_EMPTY, "gameId is empty", trackCustomData)
            return
        }
        val url = template.replace(GAME_ID_PLACEHOLDER, id)
        if (!isHttpUrl(url)) {
            SdkLog.e("navigateToGame failed: invalid url=$url")
            BehaviorTracker.gameOpenFailed(id, LampsErrorCode.PAGE_URL_INVALID, "invalid game url", trackCustomData)
            return
        }
        val targetUrl = appendEncodedQuery(url, options.encodedQuery, GAME_ID_PARAM)
        context.startActivity(
            GameWebViewActivity.buildIntent(
                context = context,
                url = targetUrl,
                pageOptions = options,
            )
        )
    }

    fun getGameCenterUrl(encodedQuery: String? = null): String? {
        val url = SdkConfig.current?.appInitData?.gameCenterPage
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return appendEncodedQuery(url, encodedQuery)
    }

    private fun appendEncodedQuery(
        url: String,
        encodedQuery: String?,
        vararg excludedKeys: String,
    ): String {
        val appendedQuery = encodedQuery?.removePrefix("?")?.takeIf { it.isNotBlank() }
            ?: return url

        val uri = Uri.parse(url)
        if (!uri.isHierarchical) return url

        val excluded = excludedKeys.toSet()
        val hashIndex = url.indexOf('#')
        if (hashIndex >= 0) {
            val fragment = url.substring(hashIndex + 1)
            if (isHashRoute(fragment)) {
                return appendQueryToHashRoute(url, hashIndex, fragment, appendedQuery, excluded)
            }
        }

        val baseQuery = uri.encodedQuery.orEmpty()
        val mergedQuery = mergeEncodedQuery(baseQuery, appendedQuery, excluded)
        if (mergedQuery == baseQuery) return url
        return uri.buildUpon()
            .encodedQuery(mergedQuery)
            .build()
            .toString()
    }

    /**
     * Hash 路由的业务参数在 `#` 后面，例如 `#/play?gameId=802`。
     * 追加 query 必须进这段，写到 `#` 前面 H5 读不到。
     */
    private fun isHashRoute(fragment: String): Boolean {
        return fragment.startsWith("/") || fragment.startsWith("?") || fragment.contains('?')
    }

    private fun appendQueryToHashRoute(
        url: String,
        hashIndex: Int,
        fragment: String,
        appendedQuery: String,
        excludedKeys: Set<String>,
    ): String {
        val queryIndex = fragment.indexOf('?')
        val fragmentPath = if (queryIndex >= 0) fragment.substring(0, queryIndex) else fragment
        val fragmentQuery = if (queryIndex >= 0) fragment.substring(queryIndex + 1) else ""
        val mergedQuery = mergeEncodedQuery(fragmentQuery, appendedQuery, excludedKeys)
        if (mergedQuery == fragmentQuery) return url
        val mergedFragment = if (mergedQuery.isEmpty()) fragmentPath else "$fragmentPath?$mergedQuery"
        return url.substring(0, hashIndex + 1) + mergedFragment
    }

    private fun mergeEncodedQuery(
        baseQuery: String,
        appendedQuery: String,
        excludedKeys: Set<String>,
    ): String {
        val queryKey = { parameter: String -> Uri.decode(parameter.substringBefore('=')) }
        return (
            baseQuery.split('&').filter { it.isNotEmpty() } +
                appendedQuery.split('&')
                    .filter { it.isNotEmpty() && queryKey(it) !in excludedKeys }
            )
            .associateBy(queryKey)
            .values
            .joinToString("&")
    }

    /** `%20` 解码后是空格，只含空白时和空 gameId 一样失败。 */
    private fun isBlankGameId(gameId: String): Boolean {
        if (gameId.isEmpty()) return true
        return Uri.decode(gameId).trim().isEmpty()
    }

    private fun isHttpUrl(url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        return (uri.scheme.equals("http", ignoreCase = true) ||
            uri.scheme.equals("https", ignoreCase = true)) &&
            !uri.host.isNullOrBlank()
    }

    private const val METRIC_TOTAL = "lamps.total"
    private const val METRIC_OAID = "lamps.oaid"
    private const val GAME_ID_PLACEHOLDER = "__GAMEID__"
    private const val GAME_ID_PARAM = "gameId"
}
