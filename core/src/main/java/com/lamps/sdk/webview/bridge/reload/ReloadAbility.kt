package com.lamps.sdk.webview.bridge.reload

import com.lamps.sdk.webview.bridge.LampsAbility
import com.lamps.sdk.webview.bridge.LampsNativeCallback
import com.lamps.sdk.webview.bridge.generateResult

import com.lamps.sdk.webview.LampsWebView
import org.json.JSONObject

/** Reloads the current page in any LampsWebView. */
internal class ReloadAbility : LampsAbility {
    override val names: Array<String> = arrayOf(METHOD_RELOAD)

    override fun executeAsync(
        webView: LampsWebView,
        methodName: String,
        params: JSONObject,
        callbackId: String?,
        callback: LampsNativeCallback
    ) {
        webView.reload()
        callback.callback(generateResult(JSONObject()), callbackId)
    }

    private companion object {
        const val METHOD_RELOAD = "lamps.common.reload"
    }
}
