package com.hoorah.rating

import android.content.Intent
import android.os.Bundle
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

class MainActivity : ComponentActivity() {

    private lateinit var statusText: TextView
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
