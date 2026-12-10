package com.hoorah.rating

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import com.bytedance.sdk.openadsdk.TTAdSdk
import com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback
import com.lamps.sdk.data.sdk.channel.RewardVideoAd
import com.lamps.sdk.reward.RewardAdShowCallback

class PangleRewardTestActivity : Activity() {

    private lateinit var slotInput: EditText
    private lateinit var loadButton: Button
    private lateinit var showButton: Button
    private lateinit var statusText: TextView
    private var rewardAd: DemoPangleRewardAd? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pangle_reward_test)
        slotInput = findViewById(R.id.pangleSlotInput)
        loadButton = findViewById(R.id.loadPangleRewardButton)
        showButton = findViewById(R.id.showPangleRewardButton)
        statusText = findViewById(R.id.pangleRewardStatus)
        if (savedInstanceState == null) {
            slotInput.setText(DemoPangleRewardAd.DEFAULT_SLOT_ID)
        }
        findViewById<Button>(R.id.closePangleTestButton).setOnClickListener { finish() }
        loadButton.setOnClickListener { loadAd() }
        showButton.setOnClickListener { showAd() }
    }

    private fun loadAd() {
        val slotId = slotInput.text.toString().trim()
        if (slotId.isEmpty()) {
            slotInput.error = getString(R.string.pangle_slot_required)
            return
        }
        if (!TTAdSdk.isInitSuccess()) {
            appendStatus(getString(R.string.pangle_sdk_not_ready))
            return
        }
        rewardAd?.release()
        val requestAd = DemoPangleRewardAd(slotId)
        rewardAd = requestAd
        loadButton.isEnabled = false
        showButton.isEnabled = false
        slotInput.isEnabled = false
        statusText.text = getString(R.string.pangle_loading, slotId)
        try {
            requestAd.loadAD(object : RewardAdSdkLoadCallback {
                override fun onLoadSuccess(ad: RewardVideoAd) {
                    updateAd(requestAd) {
                        loadButton.isEnabled = true
                        slotInput.isEnabled = true
                        showButton.isEnabled = true
                        appendStatus(getString(R.string.pangle_loaded))
                    }
                }

                override fun onLoadFailed(code: Int, message: String?, ad: RewardVideoAd?) {
                    updateAd(requestAd) {
                        finishAd()
                        appendStatus(getString(R.string.pangle_load_failed, code, message.orEmpty()))
                    }
                }
            })
        } catch (error: Exception) {
            finishAd()
            appendStatus(getString(R.string.pangle_request_error, error.message.orEmpty()))
        }
    }

    private fun showAd() {
        val ad = rewardAd ?: return
        showButton.isEnabled = false
        loadButton.isEnabled = false
        slotInput.isEnabled = false
        appendStatus(getString(R.string.pangle_showing))
        try {
            ad.showAD(this, object : RewardAdShowCallback {
                override fun onAdShown() = updateAd(ad) {
                    appendStatus(getString(R.string.pangle_shown))
                }

                override fun onAdClicked() = updateAd(ad) {
                    appendStatus(getString(R.string.pangle_clicked))
                }

                override fun onAdRewarded() = updateAd(ad) {
                    appendStatus(getString(R.string.pangle_rewarded))
                }

                override fun onAdClosed() = updateAd(ad) {
                    appendStatus(getString(R.string.pangle_closed))
                    finishAd()
                }

                override fun onAdShowFailed(code: Int, message: String?) = updateAd(ad) {
                    appendStatus(getString(R.string.pangle_show_failed, code, message.orEmpty()))
                    finishAd()
                }
            })
        } catch (error: Exception) {
            finishAd()
            appendStatus(getString(R.string.pangle_request_error, error.message.orEmpty()))
        }
    }

    private fun updateAd(ad: DemoPangleRewardAd, update: () -> Unit) {
        runOnUiThread {
            if (!isFinishing && !isDestroyed && rewardAd === ad) update()
        }
    }

    private fun appendStatus(message: String) {
        statusText.append("\n$message")
    }

    private fun finishAd() {
        rewardAd?.release()
        rewardAd = null
        showButton.isEnabled = false
        loadButton.isEnabled = true
        slotInput.isEnabled = true
    }

    override fun onDestroy() {
        rewardAd?.release()
        rewardAd = null
        super.onDestroy()
    }
}
