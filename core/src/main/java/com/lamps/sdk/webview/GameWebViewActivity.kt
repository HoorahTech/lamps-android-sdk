package com.lamps.sdk.webview

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import com.lamps.sdk.data.behavior.BehaviorTracker
import com.lamps.sdk.data.behavior.GameSession
import com.lamps.sdk.data.init.AppInitDataLoader
import com.lamps.sdk.webview.bridge.back.BackAbilityUtil
import com.lamps.sdk.webview.view.GameWebViewActionBar
import com.lamps.sdk.webview.view.StatusBarApplier

internal class GameWebViewActivity : Activity() {
    private lateinit var webView: LampsWebView
    private lateinit var initialUrl: String
    private var session: GameSession? = null
    private lateinit var actionBar: GameWebViewActionBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        initialUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        if (initialUrl.isBlank()) {
            finish()
            return
        }

        setContentView(createContentView())
        val options = pageOptions()
        session = BehaviorTracker.openGame(
            options.gameId.trim(),
            options.trackCustomData.orEmpty(),
        )
            .also { webView.gameSession = it }
        StatusBarApplier.applyDefault(this, webView)
        attachActionBar()
        AppInitDataLoader.refreshIfStale()
        webView.loadUrl(initialUrl)
    }

    override fun onResume() {
        super.onResume()
        if (::webView.isInitialized) {
            webView.onResume()
        }
    }

    override fun onPause() {
        if (::webView.isInitialized) {
            webView.onPause()
        }
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!::webView.isInitialized || !BackAbilityUtil.handleBackPressed(this, webView)) {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        session?.let(BehaviorTracker::closeGame)
        if (::webView.isInitialized) {
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun pageOptions(): GamePageOptions {
        @Suppress("DEPRECATION")
        return intent.getSerializableExtra(EXTRA_PAGE_OPTIONS) as? GamePageOptions
            ?: GamePageOptions()
    }

    private fun createContentView(): View {
        webView = LampsWebView(this).apply {
            setTrackCustomData(pageOptions().trackCustomData.orEmpty())
        }
        return FrameLayout(this).apply {
            addView(
                webView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
    }

    private fun attachActionBar() {
        actionBar = GameWebViewActionBar(this).apply {
            visibility = View.GONE
        }
        addContentView(
            actionBar.apply {
                setOnRestartClickListener {
                    if (webView.url.isNullOrBlank() || webView.url != initialUrl) {
                        webView.loadUrl(initialUrl)
                    } else {
                        webView.reload()
                    }
                }
                setOnExitClickListener { finish() }
            },
            FrameLayout.LayoutParams(dp(86), dp(32), Gravity.TOP or Gravity.START)
        )
    }

    internal fun setGameActionBarVisible(visible: Boolean) {
        if (::actionBar.isInitialized) actionBar.setBarVisible(visible)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    companion object {
        const val EXTRA_URL = "extra_url"
        const val EXTRA_PAGE_OPTIONS = "extra_page_options"

        @JvmStatic
        @JvmOverloads
        fun buildIntent(
            context: Context,
            url: String,
            pageOptions: GamePageOptions = GamePageOptions(),
        ): Intent {
            return Intent(context, GameWebViewActivity::class.java).apply {
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_PAGE_OPTIONS, pageOptions)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }
    }
}
