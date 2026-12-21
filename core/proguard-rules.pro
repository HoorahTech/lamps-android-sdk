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
-keep class com.lamps.sdk.webview.LampsWebView { *; }
-keep class com.lamps.sdk.webview.GameCenterPageOptions { public *; }
-keep class com.lamps.sdk.webview.GamePageOptions { public *; }
-keep class com.lamps.sdk.provider.LampsProvider { *; }
-keep class * implements com.lamps.sdk.data.sdk.provider.ISdkProvider { *; }
-keep class com.lamps.sdk.data.sdk.provider.ISdkProvider$* { *; }
-keep class com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback$* { *; }
-keep class com.lamps.sdk.reward.RewardAdShowCallback$* { *; }
-keep class com.lamps.sdk.debug.LampsSdkDebug { public *; }
-keep class com.lamps.sdk.debug.LampsSdkDebugItem { public *; }
-keep class com.lamps.sdk.debug.LampsSdkDebugSection { public *; }

# ABI used by optional channel AARs.
-keep interface com.lamps.sdk.data.sdk.provider.ISdkProvider { public *; }
-keep class com.lamps.sdk.data.sdk.provider.SdkProviderRegistry { public *; }
-keep class com.lamps.sdk.data.sdk.channel.RewardAdSdkLoadCallback { public *; }
-keep class com.lamps.sdk.data.sdk.channel.RewardVideoAd { public *; }
-keep enum com.lamps.sdk.data.sdk.channel.SdkChannel { public *; }
-keep interface com.lamps.sdk.data.sdk.channel.SdkInitCallback { public *; }
-keep class com.lamps.sdk.reward.LampsRewardAd { public *; }
-keep interface com.lamps.sdk.reward.RewardAdLoadCallback { public *; }
-keep interface com.lamps.sdk.reward.RewardAdProvider { public *; }
-keep class com.lamps.sdk.reward.RewardAdInfo { public *; }
-keep interface com.lamps.sdk.reward.RewardAdShowCallback { public *; }
-keep class com.lamps.sdk.data.init.ChannelInfoResponse { public *; }
-keep class com.lamps.sdk.data.init.RewardSlotResponse { public *; }
# Channel AARs call getType()/RewardSlotType.BD by the original names.
# Keeping RewardSlotResponse alone still lets R8 rename this enum and rewrite the getter descriptor.
-keep enum com.lamps.sdk.data.init.RewardSlotType { public *; }
# Kotlin object, not an enum. const values are inlined, but keep the type for non-const access.
-keep class com.lamps.sdk.core.LampsErrorCode { public *; }
-keep class com.lamps.sdk.data.sdk.reward.RewardAdErrorCode { public *; }
-keep class com.lamps.sdk.utils.HttpUtils { public *; }
-keep class com.lamps.sdk.utils.HttpResponse { public *; }
-keep class com.lamps.sdk.BuildConfig { public *; }
-keep class com.lamps.sdk.utils.SdkLog { public *; }

# Optional pay modules implement this contract after core is obfuscated.
-keep interface com.lamps.sdk.pay.PayChannel { *; }
-keep class com.lamps.sdk.pay.PayProvider { *; }
-keep class com.lamps.sdk.pay.PayBridgeResult { *; }

# H5 JavaScript bridge methods are looked up by their declared names.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
