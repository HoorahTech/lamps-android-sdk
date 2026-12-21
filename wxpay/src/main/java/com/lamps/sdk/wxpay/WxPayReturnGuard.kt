package com.lamps.sdk.wxpay

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewTreeObserver
import com.lamps.sdk.utils.SdkLog
import java.util.concurrent.CountDownLatch

/**
 * Dual-app WeChat shows a system chooser before the cashier opens. Canceling that
 * chooser never reaches [LampsWxPay], so this watches the host page returning to
 * the foreground and closes the session when WeChat still has not callbacked.
 */
internal class WxPayReturnGuard(
    private val activity: Activity,
    private val session: WxPaySession.PendingPay
) : Application.ActivityLifecycleCallbacks, ViewTreeObserver.OnWindowFocusChangeListener {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val application = activity.application

    @Volatile
    private var started = false

    @Volatile
    private var stopped = false

    private var leftForeground = false
    private var resumed = false

    private val checkReturn = Runnable { checkReturnedWithoutCallback() }

    private fun checkReturnedWithoutCallback() {
        if (stopped || !leftForeground || !resumed) return
        if (!WxPaySession.isActive(session)) return
        if (activity.isFinishing || activity.isDestroyed) return
        if (!activity.hasWindowFocus()) {
            mainHandler.postDelayed(checkReturn, RETURN_DELAY_MS)
            return
        }
        SdkLog.w("wxpay returned without callback, treat as cancel")
        WxPaySession.complete(session, WxPaySession.cancelResult())
    }

    fun start() {
        runOnMainBlocking {
            if (stopped || started) return@runOnMainBlocking
            if (activity.isFinishing || activity.isDestroyed) return@runOnMainBlocking
            started = true
            resumed = activity.hasWindowFocus()
            application.registerActivityLifecycleCallbacks(this)
            activity.window?.decorView?.viewTreeObserver
                ?.takeIf { it.isAlive }
                ?.addOnWindowFocusChangeListener(this)
        }
    }

    fun stop() {
        stopped = true
        runOnMainBlocking {
            mainHandler.removeCallbacks(checkReturn)
            if (!started) return@runOnMainBlocking
            started = false
            application.unregisterActivityLifecycleCallbacks(this)
            activity.window?.decorView?.viewTreeObserver
                ?.takeIf { it.isAlive }
                ?.removeOnWindowFocusChangeListener(this)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        if (stopped) return
        if (hasFocus) {
            onReturned()
        } else {
            onLeft()
        }
    }

    override fun onActivityPaused(paused: Activity) {
        if (paused === activity) onLeft()
    }

    override fun onActivityResumed(resumedActivity: Activity) {
        if (resumedActivity === activity) onReturned()
    }

    override fun onActivityDestroyed(destroyed: Activity) {
        if (destroyed === activity) {
            mainHandler.removeCallbacks(checkReturn)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    private fun onLeft() {
        if (stopped) return
        leftForeground = true
        resumed = false
        mainHandler.removeCallbacks(checkReturn)
    }

    private fun onReturned() {
        if (stopped) return
        resumed = true
        if (!leftForeground) return
        mainHandler.removeCallbacks(checkReturn)
        mainHandler.postDelayed(checkReturn, RETURN_DELAY_MS)
    }

    private fun runOnMainBlocking(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
            return
        }
        val latch = CountDownLatch(1)
        mainHandler.post {
            try {
                block()
            } finally {
                latch.countDown()
            }
        }
        var interrupted = false
        while (true) {
            try {
                latch.await()
                break
            } catch (error: InterruptedException) {
                interrupted = true
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt()
        }
    }

    private companion object {
        const val RETURN_DELAY_MS = 1_000L
    }
}
