package com.lamps.sdk.wxpay

import com.lamps.sdk.pay.PayChannel
import com.tencent.mm.opensdk.modelbase.BaseResp
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

internal object WxPaySession {
    const val PAY_TIMEOUT_MS = 10 * 60 * 1000L

    @Volatile
    var appId: String = ""
        private set

    private val pending = AtomicReference<PendingPay?>(null)

    fun begin(appId: String): PendingPay? {
        val next = PendingPay()
        if (!pending.compareAndSet(null, next)) {
            return null
        }
        this.appId = appId
        return next
    }

    fun isActive(session: PendingPay): Boolean {
        return pending.get() === session && session.result == null
    }

    fun complete(resp: BaseResp?) {
        val errCode = resp?.errCode ?: -1
        val msg = when (errCode) {
            0 -> "success"
            -2 -> "cancel"
            else -> "fail"
        }
        complete(
            JSONObject()
                .put("msg", msg)
                .put("channel", PayChannel.WXPAY)
                .put("resultStatus", errCode.toString())
                .put("result", resp?.errStr.orEmpty())
                .put("memo", "")
        )
    }

    fun complete(result: JSONObject) {
        pending.get()?.complete(result)
    }

    fun complete(session: PendingPay, result: JSONObject) {
        session.complete(result)
    }

    fun await(session: PendingPay): JSONObject {
        val finished = session.latch.await(PAY_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        if (!finished) {
            session.complete(messageResult("微信支付超时"))
        }
        return release(session)
    }

    fun abandon(session: PendingPay, result: JSONObject): JSONObject {
        session.complete(result)
        return release(session)
    }

    private fun release(session: PendingPay): JSONObject {
        val result = session.result ?: messageResult("微信支付失败")
        pending.compareAndSet(session, null)
        return result
    }

    fun messageResult(msg: String): JSONObject {
        return JSONObject().put("msg", msg)
    }

    internal class PendingPay {
        val latch = CountDownLatch(1)

        @Volatile
        var result: JSONObject? = null
            private set

        @Synchronized
        fun complete(result: JSONObject) {
            if (this.result != null) return
            this.result = result
            latch.countDown()
        }
    }
}
