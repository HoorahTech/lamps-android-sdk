package com.hoorah.rating

import android.app.Activity
import com.lamps.sdk.pay.PayBridgeResult
import com.lamps.sdk.pay.PayChannel
import org.json.JSONObject

internal object DemoPay {
    const val CHANNEL_WXPAY = "wxpay"
    const val CHANNEL_ALIPAY = "alipay"

    fun orderParams(channel: String, raw: String): JSONObject {
        val trimmed = raw.trim()
        if (channel == CHANNEL_ALIPAY) {
            val orderInfo = parseJson(trimmed)?.optString("orderInfo")?.trim().orEmpty()
                .ifEmpty { trimmed }
            return JSONObject()
                .put("channel", CHANNEL_ALIPAY)
                .put("orderInfo", orderInfo)
        }
        val parsed = JSONObject(trimmed)
        if (parsed.optString("channel").isNotBlank()) return parsed
        return JSONObject()
            .put("channel", CHANNEL_WXPAY)
            .put("backInfo", parsed)
    }

    fun pay(activity: Activity, channel: String, params: JSONObject): JSONObject {
        val payChannel = findChannel(channel)
            ?: return PayBridgeResult.error(channel, "暂不支持该支付渠道: $channel")
        return payChannel.pay(activity, params)
    }

    fun pretty(raw: String): String {
        return runCatching { JSONObject(raw).toString(2) }.getOrDefault(raw)
    }

    private fun parseJson(raw: String): JSONObject? {
        if (!raw.startsWith("{")) return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    private fun findChannel(channel: String): PayChannel? {
        return runCatching {
            val registryClass = Class.forName("com.lamps.sdk.pay.PayChannelRegistry")
            val registry = registryClass.getField("INSTANCE").get(null)
            registryClass.getMethod("find", String::class.java)
                .invoke(registry, channel) as? PayChannel
        }.getOrNull() ?: findChannelObject(channel)
    }

    private fun findChannelObject(channel: String): PayChannel? {
        val className = when (channel) {
            CHANNEL_WXPAY -> "com.lamps.sdk.wxpay.WxPayPayChannel"
            CHANNEL_ALIPAY -> "com.lamps.sdk.alipay.AlipayPayChannel"
            else -> return null
        }
        return runCatching {
            val clazz = Class.forName(className)
            clazz.getField("INSTANCE").get(null) as? PayChannel
        }.getOrNull()
    }
}
