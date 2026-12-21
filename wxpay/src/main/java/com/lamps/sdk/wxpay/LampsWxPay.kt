package com.lamps.sdk.wxpay

import android.app.Activity
import android.content.Intent
import com.lamps.sdk.utils.SdkLog
import com.tencent.mm.opensdk.constants.ConstantsAPI
import com.tencent.mm.opensdk.modelbase.BaseReq
import com.tencent.mm.opensdk.modelbase.BaseResp
import com.tencent.mm.opensdk.openapi.IWXAPIEventHandler
import com.tencent.mm.opensdk.openapi.WXAPIFactory

/**
 * Hosts that already have `{applicationId}.wxapi.WXPayEntryActivity` should keep that class
 * and forward WeChat callbacks here from onCreate / onNewIntent.
 */
object LampsWxPay {
    @JvmStatic
    fun handleIntent(activity: Activity, intent: Intent?): Boolean {
        if (intent == null) return false
        val appId = WxPaySession.appId
        if (appId.isEmpty()) return false
        return try {
            val api = WXAPIFactory.createWXAPI(activity, appId, false)
            api.handleIntent(intent, HostPayRespHandler())
        } catch (error: Throwable) {
            SdkLog.w("wxpay handleIntent failed: ${error.javaClass.simpleName}")
            false
        }
    }

    private class HostPayRespHandler : IWXAPIEventHandler {
        override fun onReq(req: BaseReq?) = Unit

        override fun onResp(resp: BaseResp?) {
            if (resp?.type == ConstantsAPI.COMMAND_PAY_BY_WX) {
                WxPaySession.complete(resp)
            }
        }
    }
}
