-keep class com.lamps.sdk.wxpay.WxPayProvider { *; }
-keep class com.lamps.sdk.wxpay.WxPayPayChannel { *; }
-keep class com.lamps.sdk.wxpay.LampsWxPay { *; }
-keep class com.lamps.sdk.wxpay.LampsWxPay$* { *; }
-keep interface com.lamps.sdk.pay.PayChannel { *; }

# WeChat Open SDK serializes public fields and dispatches callbacks by name.
-keep class com.tencent.mm.opensdk.** { *; }
-keep class com.tencent.wxop.** { *; }
-keep class com.tencent.mm.sdk.** { *; }
-keep class * implements com.tencent.mm.opensdk.openapi.IWXAPIEventHandler { *; }

# WeChat returns to {applicationId}.wxapi.WXPayEntryActivity by the original class name.
# Keep the host wxapi package so the consuming app does not need extra pay rules.
-keep class **.wxapi.** { *; }
