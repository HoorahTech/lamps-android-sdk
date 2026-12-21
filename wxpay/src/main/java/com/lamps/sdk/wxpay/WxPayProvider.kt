package com.lamps.sdk.wxpay

import com.lamps.sdk.pay.PayChannel
import com.lamps.sdk.pay.PayProvider

class WxPayProvider : PayProvider() {
    override fun createChannel(): PayChannel = WxPayPayChannel
}
