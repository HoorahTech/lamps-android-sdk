package com.lamps.sdk.wxpay

import android.app.Activity
import android.content.ComponentName
import android.content.pm.PackageManager
import com.lamps.sdk.pay.PayChannel
import com.lamps.sdk.utils.SdkLog
import com.tencent.mm.opensdk.constants.Build
import com.tencent.mm.opensdk.modelpay.PayReq
import com.tencent.mm.opensdk.openapi.WXAPIFactory
import org.json.JSONObject

internal object WxPayPayChannel : PayChannel {
    override val channel: String = PayChannel.WXPAY

    override fun pay(activity: Activity, params: JSONObject): JSONObject {
        val payInfo = readPayInfo(params)
            ?: return WxPaySession.errorResult("backInfo 为空")
        val payReq = parsePayReq(payInfo)
            ?: return WxPaySession.errorResult("微信支付参数不完整")
        if (!hasPayEntry(activity)) {
            return WxPaySession.errorResult("未配置微信支付回调页")
        }

        val session = WxPaySession.begin(payReq.appId, payReq.prepayId)
            ?: return WxPaySession.errorResult("已有进行中的微信支付")
        val returnGuard = WxPayReturnGuard(activity, session)
        return try {
            if (Thread.currentThread().isInterrupted ||
                activity.isFinishing ||
                activity.isDestroyed
            ) {
                WxPaySession.complete(
                    session,
                    WxPaySession.errorResult("当前页面不可用")
                )
                return WxPaySession.await(session)
            }
            returnGuard.start()
            val launchError = sendPayReq(activity, payReq, session)
            if (launchError != null) {
                WxPaySession.complete(session, launchError)
            }
            WxPaySession.await(session)
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
            return WxPaySession.abandon(
                session,
                WxPaySession.errorResult("微信支付失败")
            )
        } catch (error: Throwable) {
            SdkLog.w("wxpay pay failed: ${error.javaClass.simpleName}")
            WxPaySession.complete(
                session,
                WxPaySession.errorResult("微信支付失败")
            )
            return try {
                WxPaySession.await(session)
            } catch (interrupted: InterruptedException) {
                Thread.currentThread().interrupt()
                WxPaySession.abandon(
                    session,
                    WxPaySession.errorResult("微信支付失败")
                )
            }
        } finally {
            returnGuard.stop()
        }
    }

    private fun sendPayReq(
        activity: Activity,
        payReq: PayReq,
        session: WxPaySession.PendingPay
    ): JSONObject? {
        if (activity.isFinishing || activity.isDestroyed) {
            return WxPaySession.errorResult("当前页面不可用")
        }
        if (!WxPaySession.isActive(session) || Thread.currentThread().isInterrupted) {
            return WxPaySession.errorResult("微信支付失败")
        }
        val api = WXAPIFactory.createWXAPI(activity.applicationContext, payReq.appId, true)
        api.registerApp(payReq.appId)
        if (!api.isWXAppInstalled) {
            return WxPaySession.errorResult("未安装微信")
        }
        if (api.wxAppSupportAPI < Build.PAY_SUPPORTED_SDK_INT) {
            return WxPaySession.errorResult("微信版本过低")
        }
        if (!WxPaySession.isActive(session) ||
            activity.isFinishing ||
            activity.isDestroyed ||
            Thread.currentThread().isInterrupted
        ) {
            return WxPaySession.errorResult("当前页面不可用")
        }
        if (!api.sendReq(payReq)) {
            return WxPaySession.errorResult("微信支付失败")
        }
        return null
    }

    private fun hasPayEntry(activity: Activity): Boolean {
        val component = ComponentName(
            activity.packageName,
            "${activity.packageName}.wxapi.WXPayEntryActivity"
        )
        return try {
            activity.packageManager.getActivityInfo(component, 0).exported
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun readPayInfo(params: JSONObject): JSONObject? {
        params.optJSONObject("backInfo")?.let { return it }
        val backInfo = params.optString("backInfo").trim()
        parseJsonObject(backInfo)?.let { return it }
        return parseJsonObject(params.optString("orderInfo").trim())
    }

    private fun parseJsonObject(raw: String): JSONObject? {
        if (!raw.startsWith("{")) return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    private fun parsePayReq(payInfo: JSONObject): PayReq? {
        val appId = firstNonEmpty(payInfo, "appid", "appId")
        val partnerId = firstNonEmpty(payInfo, "partnerid", "partnerId")
        val prepayId = firstNonEmpty(payInfo, "prepayid", "prepayId")
        val nonceStr = firstNonEmpty(payInfo, "noncestr", "nonceStr")
        val timeStamp = firstNonEmpty(payInfo, "timestamp", "timeStamp")
        val packageValue = firstNonEmpty(payInfo, "package", "packageValue").ifEmpty { "Sign=WXPay" }
        val sign = firstNonEmpty(payInfo, "sign")
        if (appId.isEmpty() || partnerId.isEmpty() || prepayId.isEmpty() ||
            nonceStr.isEmpty() || timeStamp.isEmpty() || sign.isEmpty()
        ) {
            return null
        }
        return PayReq().apply {
            this.appId = appId
            this.partnerId = partnerId
            this.prepayId = prepayId
            this.nonceStr = nonceStr
            this.timeStamp = timeStamp
            this.packageValue = packageValue
            this.sign = sign
        }
    }

    private fun firstNonEmpty(json: JSONObject, vararg keys: String): String {
        keys.forEach { key ->
            val value = json.optString(key).trim()
            if (value.isNotEmpty() && value != "null") return value
        }
        return ""
    }
}
