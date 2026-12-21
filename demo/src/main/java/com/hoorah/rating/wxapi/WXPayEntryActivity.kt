package com.hoorah.rating.wxapi

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.lamps.sdk.wxpay.LampsWxPay

/**
 * 微信要求宿主提供 `{applicationId}.wxapi.WXPayEntryActivity`。
 * Demo 作为宿主示例，把回调转给 Lamps。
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
