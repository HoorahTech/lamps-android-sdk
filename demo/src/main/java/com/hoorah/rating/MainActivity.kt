package com.hoorah.rating

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.google.android.material.button.MaterialButtonToggleGroup
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.lamps.sdk.LampsSdk
import com.lamps.sdk.LampsUser
import com.lamps.sdk.config.GameCenterConfig
import com.lamps.sdk.config.LampsConfig
import com.lamps.sdk.config.NightMode
import com.lamps.sdk.pay.PayBridgeResult
import org.json.JSONObject
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {

    private lateinit var statusText: TextView
    private lateinit var payChannelGroup: MaterialButtonToggleGroup
    private lateinit var payParamsInput: EditText
    private lateinit var startPayButton: Button
    private lateinit var payResultText: TextView
    private var wxPayDraft = ""
    private var alipayDraft = ""
    private var showingPayChannel = DemoPay.CHANNEL_WXPAY
    private val onSdkStatusChanged = { refreshStatus() }
    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        val contents = result.contents ?: return@registerForActivityResult
        DemoSchemaDispatcher.dispatch(this, contents)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.sdkStatusText)
        SdkToolsBinder.bind(this, findViewById(R.id.openSdkToolsButton))

        findViewById<Button>(R.id.openPangleRewardTestButton).setOnClickListener {
            startActivity(Intent(this, PangleRewardTestActivity::class.java))
        }

        findViewById<Button>(R.id.scanSchemaButton).setOnClickListener {
            scanLauncher.launch(scanOptions())
        }

        findViewById<Button>(R.id.navigateGameCenterButton).setOnClickListener {
            LampsSdk.navigateToGameCenter(this, selectedGameCenterConfig())
        }

        findViewById<Button>(R.id.navigateGameButton).setOnClickListener {
            val gameId = findViewById<EditText>(R.id.gameIdInput).text?.toString().orEmpty()
            LampsSdk.navigateToGame(this, gameId)
        }

        findViewById<Button>(R.id.getGameCenterFragmentButton).setOnClickListener {
            startActivity(Intent(this, DemoTabActivity::class.java))
        }

        findViewById<Button>(R.id.updateUserTagsButton).setOnClickListener {
            val tags = textOf(R.id.userTagsInput)
                .split(',', '，', ';', '；', ' ', '\n', '\t')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            val accepted = LampsSdk.updateConfig(
                LampsConfig.Builder()
                    .setUserPortraits(tags)
                    .build()
            )
            Toast.makeText(
                this,
                if (accepted) {
                    if (tags.isEmpty()) "已清空用户标签" else "已同步用户标签：${tags.joinToString(",")}"
                } else {
                    "SDK 未初始化，未更新"
                },
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<Button>(R.id.updateUserButton).setOnClickListener {
            val accepted = LampsSdk.updateUser(
                LampsUser.Builder()
                    .setUserId(textOf(R.id.userIdInput))
                    .setNickname(textOf(R.id.nicknameInput))
                    .setAvatar(textOf(R.id.avatarInput))
                    .build()
            )
            Toast.makeText(
                this,
                if (accepted) "已同步登录用户" else "userId 为空，未更新",
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<Button>(R.id.clearUserButton).setOnClickListener {
            LampsSdk.clearUser()
            Toast.makeText(this, "已退出登录", Toast.LENGTH_SHORT).show()
        }

        bindPay()

        if (savedInstanceState == null) {
            dispatchViewIntent(intent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchViewIntent(intent)
    }

    private fun scanOptions(): ScanOptions {
        return ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt(getString(R.string.scan_schema_prompt))
            setBeepEnabled(false)
            setOrientationLocked(true)
        }
    }

    private fun dispatchViewIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val raw = intent.dataString ?: return
        DemoSchemaDispatcher.dispatch(this, raw)
    }

    override fun onStart() {
        super.onStart()
        DemoApplication.addSdkStatusListener(onSdkStatusChanged)
    }

    override fun onStop() {
        DemoApplication.removeSdkStatusListener(onSdkStatusChanged)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        if (!::statusText.isInitialized) return
        statusText.text = buildStatusText()
    }

    private fun buildStatusText(): String {
        val ready = if (LampsSdk.isSdkReady()) "已就绪" else "未就绪"
        return buildString {
            append("${LampsSdk.getSdkVersion()} · $ready")
            append("\nappId ${DemoApplication.DEMO_APP_ID}")
            DemoApplication.lastStartError?.let { error ->
                append("\n$error")
            }
        }
    }

    private fun bindPay() {
        payChannelGroup = findViewById(R.id.payChannelGroup)
        payParamsInput = findViewById(R.id.payParamsInput)
        startPayButton = findViewById(R.id.startPayButton)
        payResultText = findViewById(R.id.payResultText)
        payParamsInput.setText(wxPayDraft)
        if (payChannelGroup.checkedButtonId == View.NO_ID) {
            payChannelGroup.check(R.id.payChannelWxpay)
        }
        payChannelGroup.addOnButtonCheckedListener { _, _, _ -> refreshPayChannel() }
        refreshPayChannel()
        startPayButton.setOnClickListener { startPay() }
    }

    private fun refreshPayChannel() {
        val channel = selectedPayChannel()
        if (channel != showingPayChannel) {
            savePayDraft(showingPayChannel)
            showingPayChannel = channel
            payParamsInput.setText(
                if (channel == DemoPay.CHANNEL_ALIPAY) alipayDraft else wxPayDraft
            )
        }
        startPayButton.setText(
            if (channel == DemoPay.CHANNEL_WXPAY) R.string.start_wxpay else R.string.start_alipay
        )
    }

    private fun savePayDraft(channel: String) {
        val text = payParamsInput.text?.toString().orEmpty()
        if (channel == DemoPay.CHANNEL_ALIPAY) {
            alipayDraft = text
        } else {
            wxPayDraft = text
        }
    }

    private fun selectedPayChannel(): String {
        return if (payChannelGroup.checkedButtonId == R.id.payChannelAlipay) {
            DemoPay.CHANNEL_ALIPAY
        } else {
            DemoPay.CHANNEL_WXPAY
        }
    }

    private fun startPay() {
        val channel = selectedPayChannel()
        val raw = payParamsInput.text?.toString()?.trim().orEmpty()
        if (raw.isEmpty()) {
            Toast.makeText(this, R.string.pay_params_required, Toast.LENGTH_SHORT).show()
            return
        }
        val orderParams = try {
            DemoPay.orderParams(channel, raw)
        } catch (_: Exception) {
            Toast.makeText(this, R.string.pay_params_invalid, Toast.LENGTH_SHORT).show()
            return
        }
        startPayButton.isEnabled = false
        payChannelGroup.isEnabled = false
        payResultText.text = getString(R.string.pay_starting)
        thread {
            val result = try {
                DemoPay.pay(this, channel, orderParams)
            } catch (error: Exception) {
                PayBridgeResult.error(channel, error.message ?: "支付失败")
            }
            runOnUiThread { onPayResult(result.toString()) }
        }
    }

    private fun onPayResult(raw: String) {
        startPayButton.isEnabled = true
        payChannelGroup.isEnabled = true
        val text = DemoPay.pretty(raw.ifBlank { "{}" })
        payResultText.text = text
        val json = runCatching { JSONObject(raw) }.getOrNull()
        val status = json?.optString("status").orEmpty()
        val detailMsg = json?.optJSONObject("detail")?.optString("msg").orEmpty()
        Toast.makeText(this, status.ifBlank { detailMsg }.ifBlank { text }, Toast.LENGTH_SHORT).show()
    }

    private fun textOf(id: Int): String {
        return findViewById<EditText>(id).text?.toString().orEmpty()
    }

    private fun selectedGameCenterConfig(): GameCenterConfig {
        val nightMode = when (findViewById<MaterialButtonToggleGroup>(R.id.gameCenterNightModeGroup).checkedButtonId) {
            R.id.nightModeDay -> NightMode.DAY
            R.id.nightModeNight -> NightMode.NIGHT
            else -> null
        }
        return demoGameCenterConfig(nightMode, hideTitle = false)
    }
}

internal fun demoGameCenterConfig(
    nightMode: NightMode? = null,
    hideTitle: Boolean = true,
): GameCenterConfig {
    return GameCenterConfig.Builder()
        .apply { if (nightMode != null) setNightMode(nightMode) }
        .setHideTitle(hideTitle)
        .build()
}
