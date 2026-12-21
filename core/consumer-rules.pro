# Runtime bridges consumed by the sdk and channel AARs.
-keep class com.lamps.sdk.core.SdkRuntime { public *; }
-keep class com.lamps.sdk.config.SdkConfig { public *; }
-keep class com.lamps.sdk.config.SdkConfig$Companion { *; }
-keep interface com.lamps.sdk.core.CoreBehaviorCallback { public *; }
-keep class com.lamps.sdk.core.CoreBehavior { public *; }
-keep interface com.lamps.sdk.core.CoreInitCallback { public *; }
-keep interface com.lamps.sdk.core.CoreTrackCallback { public *; }
-keep interface com.lamps.sdk.core.CoreRewardMonitorCallback { public *; }
-keep interface com.lamps.sdk.core.CoreOaidProvider { public *; }
-keep interface com.lamps.sdk.core.CoreNightModeProvider { public *; }
-keep interface com.lamps.sdk.reward.RewardAdProvider { public *; }
-keep class com.lamps.sdk.reward.RewardAdInfo { public *; }
-keep class com.lamps.sdk.webview.LampsWebView { *; }
-keep class com.lamps.sdk.webview.GameCenterPageOptions { public *; }
-keep class com.lamps.sdk.webview.GameCenterPageOptions { public *; }
-keep class com.lamps.sdk.webview.GamePageOptions { public *; }
-keep class com.lamps.sdk.provider.LampsProvider { *; }
# Channel implementations are registered by javaClass. R8 may otherwise merge
# similarly shaped providers, and the later register would drop the earlier one.
-keep interface com.lamps.sdk.data.sdk.provider.ISdkProvider { *; }
-keep class * implements com.lamps.sdk.data.sdk.provider.ISdkProvider { *; }
-keep class com.lamps.sdk.data.sdk.provider.ISdkProvider$* { *; }
-keep class com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback$* { *; }
-keep class com.lamps.sdk.reward.RewardAdShowCallback$* { *; }
-keep class com.lamps.sdk.debug.LampsSdkDebug { public *; }
-keep class com.lamps.sdk.debug.LampsSdkDebugItem { public *; }
-keep class com.lamps.sdk.debug.LampsSdkDebugSection { public *; }

# Optional pay modules implement this contract. Keep it stable when the host app shrinks.
-keep interface com.lamps.sdk.pay.PayChannel { *; }
-keep class com.lamps.sdk.pay.PayProvider { *; }
-keep class com.lamps.sdk.pay.PayBridgeResult { *; }

# H5 JavaScript bridge methods are looked up by their declared names.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
