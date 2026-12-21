# Lamps Android SDK

Lamps Android SDK 为 Android 应用提供统一的初始化、游戏中心页面、广告能力接入。

## 更新日志

| 版本 | 日期 | 更新内容 |
| --- | --- | --- |
| 1.0.6 | 2026-10-22 | 弱网/断网展示错误页，可重试；config 按服务端间隔刷新，未下发时 5 分钟；穿山甲激励支持服务端竞价；穿山甲激励到达即回调成功 |
| 1.0.5 | 2026-10-10 | 混淆优化，埋点和激励监测回调经统一入口转发，避免 release 被裁掉 |
| 1.0.4 | 2026-10-10 | 支持接入方注册埋点回调、激励视频监测回调 |
| 1.0.3 | 2026-10-08 | 游戏中心支持隐藏标题；修复 WebView 横向滑动冲突；修复游戏页重启按钮重复打开 |
| 1.0.2 | 2026-09-24 | 内嵌模式不再改宿主状态栏和导航栏；游戏中心支持运行中切换日夜间；页面销毁后不再回调 |
| 1.0.1 | 2026-09-21 | 支持日夜间，可全局设置，单次打开游戏中心可单独覆盖 |
| 1.0.0 | 2026-09-04 | 正式版：初始化、游戏中心、激励视频（穿山甲 / 优量汇 / 汇川） |


## 环境要求

- Android API 24 及以上
- Kotlin 1.9+ 或兼容的 Java/Kotlin Android 工程
- 网络权限：`android.permission.INTERNET`

接入 `taku` 渠道时，宿主仓库需要包含 Taku 国内官网 Maven。`taku` 模块会传递官方 `core-taku`（已内置国内扩展与激励视频）以及 ADX Necessary 的 `adapter-taku-sdm` + `sdm-sdk-cn`，**不引入 CSJ/GDT 等三方广告平台 adapter**：

```kotlin
repositories {
    maven("https://jfrog.takuad.com/artifactory/china_sdk")
}
```

## 安装

引入 sdk 和需要的广告渠道模块。未使用的渠道不要引入。

```kotlin
dependencies {
    implementation("io.github.hoorahtech:sdk:<version>")    // 必选
    implementation("io.github.hoorahtech:pangle:<version>") // 可选
    implementation("io.github.hoorahtech:ylh:<version>")    // 可选
    implementation("io.github.hoorahtech:noah:<version>")   // 可选，已内置 Noah SDK
    implementation("io.github.hoorahtech:taku:<version>")   // 可选，塔酷聚合。POM 会传递官方 core-taku + ADX Necessary
    implementation("io.github.hoorahtech:custom-ad:<version>") // 可选，宿主提供的激励视频
    implementation("io.github.hoorahtech:alipay:<version>") // 可选，支付宝。POM 会传递官方支付宝 SDK
    implementation("io.github.hoorahtech:wxpay:<version>") // 可选，微信支付。POM 会传递官方微信 Open SDK
    debugImplementation("io.github.hoorahtech:sdk-tools:<version>") // 仅调试
}
```

支付走 H5 Bridge `lamps.thirdPartyPay.order`。只引入对应模块即可，初始化不用加支付开关。接入微信时，宿主必须自己提供已导出的 `{applicationId}.wxapi.WXPayEntryActivity`，在 `onCreate` / `onNewIntent` 调用 `LampsWxPay.handleIntent`，并由宿主关闭该页面。`handleIntent` 返回 `false` 时，宿主继续处理自己的微信支付。Manifest 需包含 `exported=true`、`launchMode=singleTask` 和 `taskAffinity` 为应用包名。此前依赖模块 activity-alias、没有自建回调页的宿主，升级后需要补上这个 Activity。详见 [docs/bridge/ThirdPartyPayAbility.md](docs/bridge/ThirdPartyPayAbility.md)。


AAR、POM、sources/Javadoc 和签名文件发布到 Maven Central：

```kotlin
repositories {
    mavenCentral()
}
```

发布目标由根目录 `gradle.properties` 的 `LAMPS_PUBLISH_TARGET` 决定，默认是 `maven`，发布到可写的 `https://nexus.hupu.io/repository/hupu-android/`；改为 `mavenCentral` 才会发布到 Maven Central。每次执行真实发布前，发布人必须确认当前目标和版本。Nexus 凭据使用 `hupuNexusUsername` / `hupuNexusPassword`，也可通过 `HUPU_NEXUS_USERNAME` / `HUPU_NEXUS_PASSWORD` 注入；Central 发布时必须将 `mavenCentralUsername` / `mavenCentralPassword` 作为 Gradle project properties 传入，或配置在 `~/.gradle/gradle.properties`，GPG 签名继续使用对应的 `signingInMemory*` 参数。所有凭据只放在本机配置或 CI Secret，不写入版本库。项目源码仓库为 `http://gitlab.hupu.com/HPBase/lamps-android-sdk.git`。

本地需要同时发布全部模块并准备交付给第三方的 AAR 时，执行：

```bash
./gradlew push
```

发布前先检查并确认目标：

```bash
grep '^LAMPS_PUBLISH_TARGET=' gradle.properties
```

也可以临时覆盖目标，例如 `./gradlew push -PLAMPS_PUBLISH_TARGET=mavenCentral -PmavenCentralUsername=<token-user> -PmavenCentralPassword=<token-password>`。未明确确认目标前，不执行真实上传。

该任务会将所有 release AAR 发布到所选仓库，并复制到根目录 `sdk_lib/`，文件名格式为 `lamps-artifactId-version.aar`，例如 `lamps-sdk-0.0.5.aar`。只构建并收集本地 AAR（不上传仓库）可执行 `./gradlew collectReleaseAars`。

Pangle 的定制二进制不随统一 `publishAll` 发布；需要单独执行对应 module 的 Maven Central 发布任务。坐标保持其 SDK 版本并使用 `pangle-` 前缀：`io.github.hoorahtech:pangle-ads-sdk-pro:7.6.1.2` 和 `io.github.hoorahtech:pangle-ads-sdk-tools:7.6.4.2`（Maven 版本不带 `-hupu`）。对应 release AAR 文件名为 `pangle-ads-sdk-pro-release.aar` 和 `pangle-ads-sdk-tools-release.aar`。因此 `pangle` 的新版本不再依赖公司 Nexus 中的 `com.pangle.cn` 坐标。`sdk-tools` 仅依赖 `core`，不再捆绑任何三方广告调试工具。

## 初始化

应在隐私协议同意后初始化 SDK。调用顺序为 `init`，然后 `startAsync`。

```kotlin
import com.lamps.sdk.LampsSdk
import com.lamps.sdk.config.LampsConfig
import com.lamps.sdk.config.NightMode
import com.lamps.sdk.core.InitCallback
import com.lamps.sdk.core.OaidProvider

val config = LampsConfig.Builder()
    .appId("your_app_id")
    .setOaidProvider(OaidProvider { mediaOaid }) // 可选；返回空值时继续初始化
    .setNightModeProvider { NightMode.DAY } // 可选；每次打开游戏中心时读取
    .setDebug(false)
    .setCustomData(mapOf("source" to "your_app"))
    .build()

LampsSdk.init(application, config)
LampsSdk.startAsync(object : InitCallback {
    override fun success() {
        // SDK 已完成初始化
    }

    override fun fail(code: Int, message: String?) {
        // 处理初始化失败
    }
})
```

`setOaidProvider` 由宿主提供 OAID 读取逻辑。未设置 provider 或返回空字符串不会阻断初始化。

接入 `taku` 时，Taku 国内 SDK 初始化所需的 App ID 与 App Key 均由服务端在 `channelList` 的 `channelAppId`、`channelAppKey` 字段下发，宿主无需传入 App Key。

未取到 App ID 或 App Key 时，SDK 只跳过 Taku 初始化（打 `warn` 日志），不会让整体 `startAsync` 失败；此时 Taku 广告位加载会返回 `1011`，其他渠道不受影响。

`setNightModeProvider` 由宿主提供全局日夜间。每次 `navigateToGameCenter` / `getGameCenterView` 都会重新读取。`GameCenterConfig.setNightMode` 有值时优先用单次配置，未设再用这个全局值；都未设置时默认日间。

`startAsync` 完成前不要使用LampsSdk能力。可使用 `LampsSdk.isSdkReady()` 查询当前状态，使用 `LampsSdk.getSdkVersion()` 获取 SDK 版本。

## 宿主激励视频 Provider

宿主引入与 `sdk` 同版本的 `io.github.hoorahtech:custom-ad` 后，可在初始化配置中调用 `setRewardAdProvider(provider)`。组件随应用启动自动注册。

接口在 `channelList` 下发 `channelId: "CUSTOM"` 和渠道名（例如 `channelName: "渠道自定义"`），在 `rewardAdSlots` 下发该渠道的有效广告位。每个匹配广告位形成一个候选，与其他下发渠道按 eCPM 竞价。广告位列表为空时，加载返回 `SLOT_NOT_FOUND`（`2003`）。

```kotlin
import com.lamps.sdk.config.LampsConfig
import com.lamps.sdk.reward.RewardAdProvider

val config = LampsConfig.Builder()
    .appId("your_app_id")
    .setRewardAdProvider(RewardAdProvider {
        AppRewardVideoAd()
    })
    .build()
```

Provider 无参创建广告实例，宿主通过自身配置选择实际广告位。展示时通过 `showAD(activity, callback)` 提供当前 `Activity`。`AppRewardVideoAd` 是宿主对现有广告能力的包装类，继承 `com.lamps.sdk.data.sdk.channel.RewardVideoAd`，实现以下方法。

- `loadAD(callback)` 加载广告，成功时调用 `callback.onLoadSuccess(this)`，失败时调用 `callback.onLoadFailed(code, message)`。每个候选创建一个独立实例，加载成功后等待 Lamps 竞价选中，再由 SDK 调用展示。
- `getAdInfo()` 可选，通过 `RewardAdInfo(ecpm)` 返回报价，单位为分。缺少有效 eCPM 时使用接口广告位的 `price`。
- `showAD(activity, callback)` 展示广告，并转发 `onAdShown`、`onAdClicked`、`onAdRewarded`、`onAdClosed`、`onAdShowFailed`。`onAdRewarded` 在宿主确认奖励有效时触发。
- `release()` 释放广告资源、回调和待执行任务。SDK 在竞价落败、展示关闭或失败，以及页面销毁时调用。

宿主加载超时与内置渠道一致：config 接口下发 `adTimeoutTime`（秒），缺失或非法时默认 2 秒。SDK 负责切回主线程处理回调，过滤重复的加载、曝光、奖励和终结回调。宿主负责提前准备其广告能力，其他渠道继续使用现有初始化配置。

Lamps 生成本轮 `requestId`，解析 `forwardSource`，并使用接口下发的广告位 ID 和渠道名上报监测。各候选加载产生 RM，最终胜出产生 WM，展示、点击、奖励分别产生 PM、CM、DM。游戏请求、曝光、点击和价格累计走现有流程。

### Demo 测试

宿主在加载广告前完成穿山甲 SDK 初始化，并将示例 `setCodeId` 中的值换成自己的激励视频代码位。

```kotlin
.setRewardAdProvider { DemoPangleRewardAd() }
```

使用 `useLocalLamps=true` 构建 `demo`，进入游戏页后触发激励视频。可通过 `adb logcat -s LampsDemo` 查看监测日志。

测试环境需为 Demo 应用下发 `CUSTOM` 渠道及有效广告位，并下发 `CSJ` 渠道的穿山甲 App ID。`DemoPangleRewardAd` 使用固定的穿山甲激励视频代码位 `988596391`。Lamps 竞价和监测使用接口下发的 `CUSTOM` 广告位。

## 登录用户

媒体在登录、资料变更或切换账号时，把当前用户整份交给 SDK。SDK 只保存在进程内存里，不写入本地，也不传给 H5、埋点和广告。`init` 前后都可以调用，不依赖 `startAsync` 成功。

`userId` 去掉空白后为空时，这次调用会被忽略，上一份用户仍保留。昵称和头像可以为空。退出登录调用 `clearUser`。

```kotlin
import com.lamps.sdk.LampsSdk
import com.lamps.sdk.LampsUser

val user = LampsUser.Builder()
    .setUserId("10086")
    .setNickname("虎扑用户")
    .setAvatar("https://example.com/a.png")
    .build()

val accepted = LampsSdk.updateUser(user)
LampsSdk.clearUser()
```

## 埋点回调

SDK 自己的上报不变。接入方可以用 `registerTrackCallback` 拿到每一次提交的埋点，转发到自己的监控，方便和 SDK 上报核对。

`action` 是事件名。`payload` 是上报接口解压后的明文 JSON，包含公共字段和 `pdata`。回调发生在产生事件的线程，不一定是主线程；回调里不要做耗时操作。同一回调实例重复注册只会收到一次。HTTP 是否成功不影响这次回调。

```kotlin
import com.lamps.sdk.core.TrackCallback

val trackCallback = TrackCallback { action, payload ->
    // 转发到接入方自己的监控
}

LampsSdk.registerTrackCallback(trackCallback)
// 不再需要时
LampsSdk.unregisterTrackCallback(trackCallback)
```

## 激励视频监测回调

激励视频监测有 5 类事件。SDK 自己的监测请求不变，接入方可以用 `registerRewardMonitorCallback` 拿到同一次事件里写入监测链接的字段。

| event | 时机 | payload 额外字段 |
| --- | --- | --- |
| `RM` | 每个广告位加载结束各一次 | `isSuccess`：`1` 有填充，`0` 无填充；无填充时 `code` 为错误码 |
| `WM` | 竞价选出胜出广告 | 无 |
| `PM` | 广告曝光 | 无 |
| `CM` | 广告点击 | 无 |
| `DM` | 激励任务完成 | `action` 为 `30` |

公共字段包括 `requestId`、`forwardSource`、`price`、`unionName`、`slotId`，以及设备信息。关闭和展示失败没有监测事件。回调发生在产生事件的线程，不一定是主线程；回调里不要做耗时操作。同一回调实例重复注册只会收到一次。服务端没下发对应监测链接时，回调仍然会来。

```kotlin
import com.lamps.sdk.core.RewardMonitorCallback

val rewardMonitorCallback = RewardMonitorCallback { event, payload ->
    // 转发到接入方自己的监控
}

LampsSdk.registerRewardMonitorCallback(rewardMonitorCallback)
LampsSdk.unregisterRewardMonitorCallback(rewardMonitorCallback)
```

## 用户行为回调

打开、退出单个游戏和整页游戏中心（`navigateToGameCenter`）时回调；内嵌的 `GameCenterView` 不回调。回调参数是 `Behavior`：`event` 为 `BehaviorEvent.OPEN` 或 `BehaviorEvent.CLOSE`，`pageType` 为 `BehaviorPageType.GAME` 或 `BehaviorPageType.GAME_CENTER`，`data` 是埋点 `params` 的 `JSONObject`，`trackCustomData` 是宿主传入的原始数据。`data` 和 `trackCustomData` 每个回调各拿一份副本，可以直接修改；`model` / `event` 等外层字段由接入方补充。回调发生在产生事件的线程，回调里不要做耗时操作。同一回调实例重复注册只会收到一次。

- 打开：页面打开即成功；跳转前校验失败（地址未下发、`gameId` 为空或只是空格/`%20`、地址无效）为失败，带 `code`、`msg`。
- 退出：手动关闭页面时回调。时长单位秒，只在退后台、熄屏时停表。游戏中心时长只看自身打开到退出，不累加游戏时长；`game_list` 带本次访问内玩过的游戏，同一游戏合并为一条。
- 自定义数据：`GameCenterConfig.setTrackCustomData` / `GameConfig.setTrackCustomData` 的每个字段会直接写进本次打开、失败和退出的 `data`。在游戏中心里打开单个游戏时，沿用进入该游戏中心时的 `setTrackCustomData`，内嵌游戏中心也同样，打开失败也带上。未设置或空 map 时不额外写字段。`updateConfig` 不会改已经回调过的数据。内嵌游戏中心自身的打开和退出不回调。
- 广告：`ad_req` 为激励视频请求次数，`ad_show` 曝光次数，`ad_clk` 点击次数，`price` 为各次曝光的 eCPM 之和，单位分。

```json
// open
{"type":"游戏","status":"失败","id":"999","code":1101,"msg":"gamePlayPageTemplate is empty","biz":"feed"}
// close
{"type":"游戏中心","duration":120,"game_list":[{"id":"999","duration":60,"ad_req":2,"ad_show":1,"ad_clk":0,"price":3500}],"biz":"home"}
```

```kotlin
import com.lamps.sdk.core.BehaviorCallback

val behaviorCallback = BehaviorCallback { behavior ->
    // behavior.event、behavior.pageType、behavior.data、behavior.trackCustomData
}

LampsSdk.registerBehaviorCallback(behaviorCallback)
// 不再需要时
LampsSdk.unregisterBehaviorCallback(behaviorCallback)
```

## 游戏中心

打开游戏中心时可传入 `GameCenterConfig`。日夜间优先 `setNightMode`；未设则每次从 `LampsConfig.setNightModeProvider` 读取；仍没有则默认日间。`setHideTitle(true)` 隐藏标题，默认不隐藏。`setEncodedQuery` 透传 deeplink 原始 query。`setTrackCustomData` 带上本次打开的自定义数据，会进入行为回调。后续扩展字段加在 Builder 上。

```kotlin
import com.lamps.sdk.config.GameCenterConfig
import com.lamps.sdk.config.NightMode

val gameCenterConfig = GameCenterConfig.Builder()
    .setNightMode(NightMode.NIGHT) // 可选；不设则用全局 provider
    .setHideTitle(true) // 可选；true 隐藏标题，默认 false
    .setEncodedQuery(uri.encodedQuery) // 可选；deeplink 原始 query
    .setTrackCustomData(mapOf("biz" to "home")) // 可选；字段直接进入行为回调 data
    .build()

LampsSdk.navigateToGameCenter(this, gameCenterConfig)
```

`setEncodedQuery` 在 `navigateToGameCenter` 和 `getGameCenterView` 打开时生效。SDK 会按原编码追加到 `gameCenterPage`，不重新编码和解码。模板是 hash 路由（`#/path` 或 `#/path?a=1`）时，参数合并进 `#` 后面的 query；普通链接仍追加在 `#` 前面。模板已有同名参数时，以 deeplink 的值为准。`updateConfig` 不会改已打开页面的 query。

可获取 `GameCenterView` 并添加到宿主布局。实现方式如下：

内嵌在可左右滑动的 Tab / ViewPager 中时，横向滑动先滚动页面里的内容，这个方向已经滚不动之后，后续滑动才交给外层切页。

页面主文档或 js/css 加载失败、或 10 秒内没加载完时，`GameCenterView` 内会盖一层"网络连接失败"兜底页，只提供"重新加载"，不提供返回，不会关闭宿主页面。配色跟随日夜间，包括 `updateConfig` 的运行时切换。

```kotlin
val gameCenterView = LampsSdk.getGameCenterView(this, gameCenterConfig)
if (gameCenterView != null) {
    container.addView(
        gameCenterView,
        ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    )
}
```

### 运行时更新配置

View 已经添加到宿主布局后，宿主自身状态发生变化（典型场景是宿主切换日夜间）时，调用 `GameCenterView.updateConfig` 同步给 SDK，调用时机由宿主控制：

```kotlin
// 宿主切换日夜间时调用
gameCenterView?.updateConfig(
    GameCenterConfig.Builder()
        .setNightMode(NightMode.DAY)
        .build()
)
```

说明：

- 目前生效字段为日夜间。传入的 `GameCenterConfig` 未设 `setNightMode` 时，按 `LampsConfig.setNightModeProvider` 现取；都没有则日间。`setHideTitle`、`setEncodedQuery`、`setTrackCustomData` 只在打开时生效。
- 与当前值相同时不会重复下发，不会触发 H5 重复渲染。
- 可从任意线程调用；`destroy()` 之后调用无效果，不会抛异常。
- 整页模式 `navigateToGameCenter` 的日夜间在打开时确定，没有这个入口。
- H5 侧通过 `lamps.common.onnightmodechange` 事件接收变化，详见 [docs/bridge/NightModeEvent.md](docs/bridge/NightModeEvent.md)。

宿主负责在 View 不再会被复用时释放资源。判断标准是"这个 `GameCenterView` 实例之后还会不会被重新展示"：不会就必须 `destroy()`，`destroy()` 之后的实例不能再加回布局。

```kotlin
override fun onDestroyView() {
    gameCenterView?.destroy()
    gameCenterView = null
    super.onDestroyView()
}
```

几个容易漏的场景：

- `ViewPager2` + `FragmentStateAdapter`：ViewHolder 被回收时 Fragment 会被真正移除，所以 `onDestroyView` 里必须 `destroy()`，否则来回滑 tab 会攒出多个还在跑的 WebView。
- `RecyclerView`：在 `onViewRecycled` 中 `destroy()`，并确保销毁后的 View 不再重新绑定；更省心的做法是整个列表只持有一个实例并复用，不要在 `onBindViewHolder` / `getView` 里新建。
- 只是临时从父容器 detach（View 之后还会加回来）时不要 `destroy()`，`destroy()` 是一次性的。

`GameCenterView.destroy()` 可以重复调用，第二次及以后无效果，所以宿主"多兜一次"是安全的。

## 打开游戏

初始化完成后，可传入 `gameId` 打开游戏页。SDK 会用服务端下发的 `gamePlayPageTemplate` 将 `__GAMEID__` 替换为传入的 `gameId`，再跳转到游戏 WebView。deeplink 原始 query 放在 `GameConfig.setEncodedQuery`。

```kotlin
import com.lamps.sdk.config.GameConfig

LampsSdk.navigateToGame(this, gameId)

val gameConfig = GameConfig.Builder()
    .setEncodedQuery(uri.encodedQuery)
    .setTrackCustomData(mapOf("biz" to "feed"))
    .build()
LampsSdk.navigateToGame(this, gameId, gameConfig)
```

`gameId` 仍按上述规则替换模板，不会改变原有逻辑；其余 query 按原编码合并。模板形如 `index.html#/play?gameId=802&inClient=Y&v=9` 时，追加结果是 `#/play?gameId=802&inClient=Y&v=9&utm_source=1`，不会把新参数写到 `#` 前面。

`gameId` 为空、只是空格或 URL 编码 `%20`、模板未下发或替换后不是完整 `http(s)` URL 时不会跳转，并回调打开失败（`1102` / `gameId is empty`）。`setEncodedQuery` 中的 `gameId` 会被忽略，避免和模板替换重复；其余同名参数以这份 query 的值为准，deeplink 内部重复参数以最后一个为准。参数为空时链接不变。普通锚点 `#fragment` 仍留在末尾，query 写在它前面。

## 初始化错误码

| code | 含义 |
| --- | --- |
| 1001 | 未调用 `init` |
| 1002 | `appId` 为空 |
| 1004 | Context 不可用 |
| 1005 | 服务端初始化配置请求失败，且无可用缓存 |
| 1006 | 初始化正在进行 |
| 1007 | 穿山甲 SDK 初始化失败 |
| 1008 | 优量汇 SDK 初始化失败 |
| 1009 | 汇川 SDK 初始化失败 |
| 1010 | 第三方 SDK 初始化分发失败 |
| 1011 | 塔酷 SDK 初始化失败 |

## 混淆与发布

SDK内部已经实现并管理好混淆规则，接入方无需关心。接入 `wxpay` 后，微信 Open SDK 和宿主 `{applicationId}.wxapi` 回调页也会随模块规则保留。

## 调试工具

`sdk-tools` 仅用于内部调试和 Demo 验证，不属于业务接入 API。正式应用不应依赖或调用其内部类。
