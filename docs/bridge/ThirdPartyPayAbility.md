# ThirdPartyPayAbility

第三方支付。对齐虎扑 `hupu.thirdPartyPay.order`：支付宝走 `alipay` 渠道，微信走 `wxpay` 渠道。宿主按需依赖可选模块：

- `alipay`：传递官方支付宝 SDK，直接调用 `PayTask.payV2` 拉起收银台。
- `wxpay`：传递官方微信 Open SDK，调用 `IWXAPI.sendReq` 拉起微信支付。宿主必须自己提供 `{applicationId}.wxapi.WXPayEntryActivity`，并在回调里调用 `LampsWxPay.handleIntent`。

未依赖对应模块时没有该渠道能力。任一支付模块接入后，`lamps.common.bridgeReady` 的 `supportedBridges` 才会包含本方法，`payChannels` 会列出已接入的 `alipay` / `wxpay`。

## Method

`lamps.thirdPartyPay.order`

H5 传入服务端签名后的支付参数，客户端拉起对应 App 完成支付，结果通过本次调用的回调返回。

调用前先看 `lamps.common.bridgeReady`：`supportedBridges` 没有 `lamps.thirdPartyPay.order` 时不要调用；有该方法时，再用 `payChannels` 判断本次 `channel` 是否可用。`payChannels` 不含某个渠道时，不要展示或调用该渠道。

### 入参 `data`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `channel` | string | 是 | 支付渠道：`alipay` 或 `wxpay`（不区分大小写，两端空白会被去除） |
| `orderInfo` | string | 支付宝必填 | 支付宝订单串（服务端签名后的 orderInfo），两端空白会被去除 |
| `backInfo` | object / string | 微信必填 | 微信预支付参数。对象字段对齐虎扑：`appid`、`partnerid`、`prepayid`、`package`、`noncestr`、`timestamp`、`sign`。也接受同义驼峰字段。值为 JSON 字符串时会再解析一次。未传 `backInfo` 时，若 `orderInfo` 是 JSON 对象字符串也可 |

支付宝：

```JSON
{
  "channel": "alipay",
  "orderInfo": "服务端签名后的支付宝订单串"
}
```

微信：

```JSON
{
  "channel": "wxpay",
  "backInfo": {
    "appid": "wx123",
    "partnerid": "1900000109",
    "prepayid": "wx201410272009395522657a690389285100",
    "package": "Sign=WXPay",
    "noncestr": "5K8264ILTKCH16CQ2502SI8ZNMTM67VS",
    "timestamp": "1414561699",
    "sign": "C380BEC2BFD727A4B6845133519F3AD6"
  }
}
```

## 返回值

通过 invoke 回调（`callbackSig`）返回。支付宝和微信使用同一套字段。

```JSON
{
  "channel": "alipay",
  "status": "success",
  "detail": {
    "code": "9000",
    "msg": ""
  }
}
```

| 字段 | 类型 | 说明 |
|---|---|---|
| `channel` | string | `alipay` 或 `wxpay`。未传 `channel` 时为空字符串 |
| `status` | string | 统一支付状态：`success` / `cancel` / `fail` |
| `detail.code` | string | 渠道原始结果码。支付宝是 `resultStatus`，微信是 `errCode` 转成的字符串。尚未拉起或拉起失败时为空字符串 |
| `detail.msg` | string | 渠道已返回时，是渠道原始说明：支付宝为 `memo`，微信为 `errStr`。调用失败或微信超时时，是 Lamps 失败说明。可能为空字符串 |

H5 先看 `status`。需要排查原因时再看 `detail.code` 和 `detail.msg`。

### `status`

| status | 含义 |
|---|---|
| `success` | 渠道返回支付成功 |
| `cancel` | 用户中途取消。微信双开选择框点取消后，也会按这个状态返回 |
| `fail` | 支付失败。包括渠道明确失败、支付宝 `8000` / `6004` 这类非成功非取消结果、微信超时，以及参数错误、渠道未接入、拉起失败。渠道已返回时 `detail.code` 有值，调用失败时 `detail.code` 为空字符串 |

### 支付宝成功

```JSON
{
  "channel": "alipay",
  "status": "success",
  "detail": {
    "code": "9000",
    "msg": ""
  }
}
```

### 支付宝用户取消

```JSON
{
  "channel": "alipay",
  "status": "cancel",
  "detail": {
    "code": "6001",
    "msg": ""
  }
}
```

### 支付宝支付失败

```JSON
{
  "channel": "alipay",
  "status": "fail",
  "detail": {
    "code": "4000",
    "msg": "支付宝原始返回的 memo"
  }
}
```

### 微信成功

```JSON
{
  "channel": "wxpay",
  "status": "success",
  "detail": {
    "code": "0",
    "msg": ""
  }
}
```

### 微信用户取消

```JSON
{
  "channel": "wxpay",
  "status": "cancel",
  "detail": {
    "code": "-2",
    "msg": ""
  }
}
```

### 微信支付失败

```JSON
{
  "channel": "wxpay",
  "status": "fail",
  "detail": {
    "code": "-1",
    "msg": "微信原始返回的 errStr"
  }
}
```

### 调用失败

```JSON
{
  "channel": "alipay",
  "status": "fail",
  "detail": {
    "code": "",
    "msg": "orderInfo 为空"
  }
}
```

### 调用失败时的 `detail.msg`

| detail.msg | 含义 |
|---|---|
| `缺少 channel` | `data` 未传 `channel` 或为空白 |
| `暂不支持该支付渠道: {channel}` | 没有对应渠道模块，或 `channel` 不是已注册渠道。未依赖 `alipay` 时，`alipay` 也会落在这里；未依赖 `wxpay` 时，`wxpay` 同理 |
| `orderInfo 为空` | 支付宝 `orderInfo` 未传或为空白 |
| `backInfo 为空` | 微信未传可用的 `backInfo` / JSON `orderInfo` |
| `微信支付参数不完整` | 微信 `appid`、`partnerid`、`prepayid`、`noncestr`、`timestamp`、`sign` 有缺失 |
| `未安装微信` | 设备未安装微信 |
| `微信版本过低` | 当前微信不支持支付 |
| `未配置微信支付回调页` | 宿主 Manifest 里没有已导出的 `{applicationId}.wxapi.WXPayEntryActivity` |
| `已有进行中的微信支付` | 上一笔微信支付还没结束，本次请求被拒绝 |
| `微信支付超时` | 拉起微信后 10 分钟内没有收到支付回调 |
| `当前页面不可用` | 找不到可用 Activity，或页面已结束 |
| `支付宝支付失败` | 已接入支付宝，但 `PayTask.payV2` 抛错 |
| `微信支付失败` | 已接入微信，但注册、拉起或回调处理抛错 / `sendReq` 失败 |
| `支付失败` | 支付任务被拒绝，或渠道实现抛出未捕获异常 |
| `unsupported method: {method}` | `method` 与 `lamps.thirdPartyPay.order` 不匹配 |

### 支付宝 `detail.code` 说明

| detail.code | status | 含义 |
|---|---|---|
| `9000` | `success` | 支付成功 |
| `6001` | `cancel` | 用户中途取消 |
| `8000` | `fail` | 正在处理中，支付结果未知 |
| `6004` | `fail` | 支付结果未知，可能已经支付成功 |
| `4000` | `fail` | 订单支付失败 |
| `5000` | `fail` | 重复请求 |
| `6002` | `fail` | 网络连接出错 |
| 其它 | `fail` | 其它支付错误，说明看 `detail.msg` |

### 微信 `detail.code` 说明

| detail.code | status | 含义 |
|---|---|---|
| `0` | `success` | 支付成功 |
| `-2` | `cancel` | 用户中途取消。微信双开选择框点取消、页面回到前台后仍无微信回调时，也按这个结果返回 |
| `-1` | `fail` | 支付失败，说明看 `detail.msg` |
| 其它 | `fail` | 其它支付错误 |

客户端结果仅作前端交互，最终以服务端支付结果为准。`success` 后应向业务服务端查单。支付宝 `8000` / `6004` 当前按 `fail` 回给 H5，是否到账仍以服务端为准。微信双开时，系统选择框取消不会走 `WXPayEntryActivity`；客户端会在页面回到前台且短时间内仍无回调时，按 `cancel` / `-2` 收口，避免下一笔支付一直唤不起来。

## 宿主接入微信

依赖 `wxpay` 后，宿主必须自己声明 `{applicationId}.wxapi.WXPayEntryActivity`。模块不再提供回调页，也不再合并 activity-alias。没有这个 Activity，或它未 `exported=true` 时，支付会返回 `未配置微信支付回调页`。

类必须放在运行时包名下的 `wxapi` 包，完整类名是 `{applicationId}.wxapi.WXPayEntryActivity`。`namespace` 或 `applicationIdSuffix` 与 `applicationId` 不一致时，Manifest 请写完整类名，不要只写 `.wxapi.WXPayEntryActivity`。

把下面的 `com.example.app` 换成宿主 `applicationId`：

```xml
<activity
    android:name="com.example.app.wxapi.WXPayEntryActivity"
    android:exported="true"
    android:launchMode="singleTask"
    android:taskAffinity="com.example.app"
    android:theme="@android:style/Theme.Translucent.NoTitleBar" />
```

如果上一版依赖模块里的 activity-alias、没有自己声明回调页，升级后需要补上这个 Activity。宿主若曾用 `tools:node="remove"` 去掉模块别名，可以删掉那段移除配置，保留自己的回调页即可。

在该 Activity 的 `onCreate` / `onNewIntent` 里先把回调交给 Lamps。`handleIntent` 只认领进行中的 Lamps 微信支付；回调带了 `prepayId` 且和当前订单不一致时返回 `false`。返回 `false` 时，宿主继续处理自己的微信支付。下面示例需要自行补上 `IWXAPIEventHandler`、`BaseReq`、`BaseResp`、`WXAPIFactory` 的 import：

```kotlin
class WXPayEntryActivity : Activity(), IWXAPIEventHandler {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleWxIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWxIntent(intent)
    }

    private fun handleWxIntent(intent: Intent?) {
        if (LampsWxPay.handleIntent(this, intent)) {
            finish()
            return
        }
        val api = WXAPIFactory.createWXAPI(this, HOST_WX_APP_ID, false)
        if (!api.handleIntent(intent, this)) {
            finish()
        }
    }

    override fun onReq(req: BaseReq?) {
        finish()
    }

    override fun onResp(resp: BaseResp?) {
        // 宿主自己的微信支付结果
        finish()
    }

    companion object {
        private const val HOST_WX_APP_ID = "wx123"
    }
}
```

只使用 Lamps 支付、没有宿主自身微信支付时，可以在调用 `LampsWxPay.handleIntent` 后直接 `finish()`。`handleIntent` 不会关闭宿主页面。

微信开放平台登记的应用包名、签名必须和宿主一致。只拷贝 AAR、不走 POM 时，宿主仍需自行依赖官方微信 Open SDK。混淆规则由 `wxpay` 的 consumer rules 自动带给宿主，包括微信 Open SDK、回调 handler，以及 `{applicationId}.wxapi` 包。接入方不用再单独加微信支付混淆规则。
