package com.lamps.sdk.webview.bridge.game

import android.net.Uri
import com.lamps.sdk.core.LampsErrorCode
import com.lamps.sdk.data.behavior.BehaviorTracker
import com.lamps.sdk.webview.GamePageOptions
import com.lamps.sdk.webview.GameWebViewActivity
import com.lamps.sdk.webview.LampsWebView
import com.lamps.sdk.webview.bridge.LampsAbility
import com.lamps.sdk.webview.bridge.LampsNativeCallback
import com.lamps.sdk.webview.bridge.generateResult
import org.json.JSONObject

/** Opens a game page in the SDK's full-screen WebView container. */
class GamePageAbility : LampsAbility {
    override val names: Array<String> = arrayOf(METHOD_OPEN, METHOD_ACTION_BAR)

    override fun executeAsync(
        webView: LampsWebView,
        methodName: String,
        params: JSONObject,
        callbackId: String?,
        callback: LampsNativeCallback
    ) {
        when (methodName) {
            METHOD_OPEN -> openGamePage(webView, params, callbackId, callback)
            METHOD_ACTION_BAR -> setActionBarVisible(webView, params, callbackId, callback)
        }
    }

    private fun openGamePage(
        webView: LampsWebView,
        params: JSONObject,
        callbackId: String?,
        callback: LampsNativeCallback
    ) {
        val url = params.optString("url").trim()
        val options = GamePageOptions(
            gameId = gameIdOf(url),
            trackCustomData = LinkedHashMap(webView.trackCustomData),
        )
        if (!isValidUrl(url)) {
            BehaviorTracker.gameOpenFailed(
                options.gameId,
                LampsErrorCode.PAGE_URL_INVALID,
                "invalid game url",
                options.trackCustomData,
            )
            callback.callback(JSONObject().put("msg", INVALID_URL_MESSAGE), callbackId)
            return
        }

        webView.context.startActivity(
            GameWebViewActivity.buildIntent(
                context = webView.context,
                url = url,
                pageOptions = options,
            )
        )
        callback.callback(JSONObject().put("msg", SUCCESS_MESSAGE), callbackId)
    }

    private fun setActionBarVisible(
        webView: LampsWebView,
        params: JSONObject,
        callbackId: String?,
        callback: LampsNativeCallback
    ) {
        if (!params.has(FIELD_VISIBLE) || params.isNull(FIELD_VISIBLE) ||
            params.opt(FIELD_VISIBLE) !is Boolean
        ) {
            callback.callback(
                generateResult(JSONObject(), ERROR_INVALID_PARAM, "visible must be boolean"),
                callbackId
            )
            return
        }
        val activity = webView.context as? GameWebViewActivity
        if (activity == null) {
            callback.callback(
                generateResult(JSONObject(), ERROR_INVALID_CONTEXT, "game page required"),
                callbackId
            )
            return
        }
        activity.setGameActionBarVisible(params.optBoolean(FIELD_VISIBLE))
        callback.callback(generateResult(JSONObject()), callbackId)
    }

    /** 游戏页是 hash 路由时 `gameId` 在 `#/play?gameId=802` 里，`#` 前后都要找。 */
    private fun gameIdOf(url: String): String = runCatching {
        val uri = Uri.parse(url)
        uri.getQueryParameter(GAME_ID_PARAM)
            ?: uri.fragment?.substringAfter('?', "")
                ?.let { Uri.parse("?$it").getQueryParameter(GAME_ID_PARAM) }
    }.getOrNull().orEmpty()

    private fun isValidUrl(url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        return (uri.scheme.equals("http", ignoreCase = true) ||
            uri.scheme.equals("https", ignoreCase = true)) &&
            !uri.host.isNullOrBlank()
    }

    private companion object {
        const val METHOD_OPEN = "lamps.game.open"
        const val METHOD_ACTION_BAR = "lamps.game.actionBar"
        const val FIELD_VISIBLE = "visible"
        const val ERROR_INVALID_PARAM = 801
        const val ERROR_INVALID_CONTEXT = 801
        const val SUCCESS_MESSAGE = "success"
        const val INVALID_URL_MESSAGE = "url 无效，须为完整 http(s) URL"
        const val GAME_ID_PARAM = "gameId"
    }
}
