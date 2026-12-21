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
 * Hosts must provide `{applicationId}.wxapi.WXPayEntryActivity` and forward
 * WeChat callbacks here from onCreate / onNewIntent.
 *
 * Returns true only when this callback belongs to the in-flight Lamps pay
 * session. Hosts that also have their own WeChat Pay should handle the
 * callback themselves when this method returns false.
 */
object LampsWxPay {
    @JvmStatic
    fun handleIntent(activity: Activity, intent: Intent?): Boolean {
        if (intent == null) return false
        val appId = WxPaySession.pendingAppId()
        if (appId.isEmpty()) return false
        return try {
            val handler = HostPayRespHandler()
            val api = WXAPIFactory.createWXAPI(activity, appId, false)
            api.handleIntent(intent, handler) && handler.consumed
        } catch (error: Throwable) {
            SdkLog.w("wxpay handleIntent failed: ${error.javaClass.simpleName}")
            false
        }
    }

    private class HostPayRespHandler : IWXAPIEventHandler {
        var consumed: Boolean = false
            private set

        override fun onReq(req: BaseReq?) = Unit

        override fun onResp(resp: BaseResp?) {
            if (resp?.type == ConstantsAPI.COMMAND_PAY_BY_WX) {
                consumed = WxPaySession.complete(resp)
            }
        }
    }
}
