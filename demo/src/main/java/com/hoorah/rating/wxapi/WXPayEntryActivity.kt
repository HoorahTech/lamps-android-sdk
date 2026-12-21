package com.hoorah.rating.wxapi

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.lamps.sdk.wxpay.LampsWxPay

/**
 * 微信要求宿主提供 `{applicationId}.wxapi.WXPayEntryActivity`。
 * Demo 只走 Lamps 支付，把回调转给 Lamps 后关闭页面。
 * 宿主如果还有自己的微信支付，应在 `handleIntent` 返回 false 时继续处理。
 */
class WXPayEntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleWxIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWxIntent(intent)
    }

    private fun handleWxIntent(intent: Intent?) {
        LampsWxPay.handleIntent(this, intent)
        finish()
    }
}
