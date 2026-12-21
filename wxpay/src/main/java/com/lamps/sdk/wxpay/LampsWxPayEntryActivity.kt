package com.lamps.sdk.wxpay

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.lamps.sdk.utils.SdkLog
import com.tencent.mm.opensdk.constants.ConstantsAPI
import com.tencent.mm.opensdk.modelbase.BaseReq
import com.tencent.mm.opensdk.modelbase.BaseResp
import com.tencent.mm.opensdk.openapi.IWXAPI
import com.tencent.mm.opensdk.openapi.IWXAPIEventHandler
import com.tencent.mm.opensdk.openapi.WXAPIFactory

/**
 * WeChat pay callback Activity. The library Manifest exposes it as
 * `{applicationId}.wxapi.WXPayEntryActivity` through an activity-alias.
 */
class LampsWxPayEntryActivity : Activity(), IWXAPIEventHandler {
    private var api: IWXAPI? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handlePayIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePayIntent(intent)
    }

    override fun onReq(req: BaseReq?) = Unit

    override fun onResp(resp: BaseResp?) {
        if (resp?.type == ConstantsAPI.COMMAND_PAY_BY_WX) {
            WxPaySession.complete(resp)
        }
        finish()
    }

    private fun handlePayIntent(intent: Intent?) {
        val appId = WxPaySession.appId
        if (intent == null || appId.isEmpty()) {
            finish()
            return
        }
        try {
            api = WXAPIFactory.createWXAPI(this, appId, false)
            val handled = api?.handleIntent(intent, this) == true
            if (!handled) {
                finish()
            }
        } catch (error: Throwable) {
            SdkLog.w("wxpay callback handleIntent failed: ${error.javaClass.simpleName}")
            finish()
        }
    }
}
