package com.lamps.sdk.pay

import org.json.JSONObject

/**
 * Unified invoke body for `lamps.thirdPartyPay.order`.
 * Channel AARs build this object and return it to H5 unchanged.
 */
object PayBridgeResult {
    const val STATUS_SUCCESS = "success"
    const val STATUS_CANCEL = "cancel"
    const val STATUS_FAIL = "fail"

    fun fromAlipay(resultStatus: String, memo: String): JSONObject {
        val status = when (resultStatus) {
            "9000" -> STATUS_SUCCESS
            "6001" -> STATUS_CANCEL
            else -> STATUS_FAIL
        }
        return envelope(
            channel = PayChannel.ALIPAY,
            status = status,
            detailCode = resultStatus,
            detailMsg = memo
        )
    }

    fun fromWxpay(errCode: Int, errStr: String): JSONObject {
        val status = when (errCode) {
            0 -> STATUS_SUCCESS
            -2 -> STATUS_CANCEL
            else -> STATUS_FAIL
        }
        return envelope(
            channel = PayChannel.WXPAY,
            status = status,
            detailCode = errCode.toString(),
            detailMsg = errStr
        )
    }

    fun error(channel: String, msg: String): JSONObject {
        return envelope(
            channel = channel,
            status = STATUS_FAIL,
            detailCode = "",
            detailMsg = msg
        )
    }

    fun timeout(channel: String, msg: String): JSONObject {
        return error(channel, msg)
    }

    private fun envelope(
        channel: String,
        status: String,
        detailCode: String,
        detailMsg: String
    ): JSONObject {
        return JSONObject()
            .put("channel", channel)
            .put("status", status)
            .put(
                "detail",
                JSONObject()
                    .put("code", detailCode)
                    .put("msg", detailMsg)
            )
    }
}
