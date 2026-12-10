package com.hoorah.rating

import android.app.Application
import android.util.Log
import com.lamps.sdk.LampsSdk
import com.lamps.sdk.config.LampsConfig
import com.lamps.sdk.config.NightMode
import com.lamps.sdk.core.BehaviorCallback
import com.lamps.sdk.core.InitCallback
import com.lamps.sdk.core.RewardMonitorCallback
import com.lamps.sdk.core.TrackCallback

class DemoApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        val accepted = LampsSdk.init(
            this,
            LampsConfig.Builder()
                .appId(DEMO_APP_ID)
                .setOaidProvider { DEMO_OAID }
                .setNightModeProvider { NightMode.DAY }
                .setDebug(true)
                .setCustomData(mapOf("source" to "demo"))
                .setUserPortraits(listOf("体育", "游戏"))
                .setRewardAdProvider { DemoPangleRewardAd() }
                .build()
        )
        Log.i(TAG, "init accepted=$accepted")

        LampsSdk.registerTrackCallback(TrackCallback { action, payload ->
            Log.i(TAG, "track action=$action payload=$payload")
        })
        LampsSdk.registerRewardMonitorCallback(RewardMonitorCallback { event, payload ->
            Log.i(TAG, "reward monitor event=$event payload=$payload")
        })
        LampsSdk.registerBehaviorCallback(BehaviorCallback { behavior ->
            Log.i(
                TAG,
                "behavior event=${behavior.event} pageType=${behavior.pageType} data=${behavior.data}"
            )
        })

        LampsSdk.startAsync(object : InitCallback {
            override fun success() {
                lastStartError = null
                Log.i(TAG, "start success, ready=${LampsSdk.isSdkReady()}")
                notifySdkStatus()
            }

            override fun fail(code: Int, message: String?) {
                lastStartError = "code=$code message=$message"
                Log.e(TAG, "start fail $lastStartError")
                notifySdkStatus()
            }
        })
    }

    companion object {
        internal lateinit var instance: DemoApplication
            private set

        const val TAG = "LampsDemo"
        const val DEMO_APP_ID = "g1e6fs9run7k"
        const val DEMO_OAID = "demo-oaid-from-media"




        @Volatile
        var lastStartError: String? = null
            private set

        private val statusListeners = java.util.concurrent.CopyOnWriteArrayList<() -> Unit>()

        fun addSdkStatusListener(listener: () -> Unit) {
            statusListeners.add(listener)
            listener()
        }

        fun removeSdkStatusListener(listener: () -> Unit) {
            statusListeners.remove(listener)
        }

        private fun notifySdkStatus() {
            statusListeners.forEach { it() }
        }
    }
}
