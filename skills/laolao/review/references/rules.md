# 规则表：查什么、怎么判、常见误报

总思路：**用了什么 × 缺了什么**。左边从代码里找「用了」的证据，右边去配置、隐私清单和代码里找「该有的凭证」。

扫描范围：
- **只看会打进 App 的代码**：跳过依赖库（Pods、node_modules）、构建产物、测试，以及服务端和工具目录（server、proxy、worker、scripts、fastlane、docs、demo 等）。服务端目录只用来判断「有没有把数据发给 AI」。
- **扫描前去掉的内容**：注释、`#if DEBUG` 和模拟器分支、SwiftUI 预览、`__DEV__` / `kDebugMode` 分支。
- **配置合在一起看**：Info.plist、Xcode 构建设置里的 `INFOPLIST_KEY_*`、XcodeGen 的 project.yml、Expo 的 app.json 和插件。其中 Expo 插件会自动写入用途说明，也算已有。
- **界面文字**：代码里的字符串，加上本地化文件（.strings、.xcstrings、strings.xml、.arb、locales/*.json）。

## 隐私清单（PRV）

| 规则 | 级别 | 用了 | 缺了 | 常见误报 |
|---|---|---|---|---|
| PRV-01 | 必拒 | Swift/ObjC 里直接用了 5 类要写理由的接口（UserDefaults、文件时间、开机时间、磁盘空间、键盘列表） | 整个项目没有 PrivacyInfo.xcprivacy（Expo 的 privacyManifests 也算有） | 几乎没有：这 5 类接口太常用了 |
| PRV-02 | 必拒 | 同上 | 有清单，但漏了某一类 | 清单在别的 target 里、没进主 App |
| PRV-03 | 高危 | 清单里写了类别 | 理由码为空，或不在苹果允许列表里 | 苹果新增了理由码而规则表没更新（见 fixes.md 对照表） |
| PRV-04 | 提醒 | 只通过跨平台库间接用到（AsyncStorage、shared_preferences、MMKV） | 自己没有清单 | 库新版本自带清单时就没事 |
| PRV-05 | 高危 | 广告或归因 SDK（AppsFlyer、Adjust、Meta、AdMob、穿山甲、优量汇、快手联盟……） | NSUserTrackingUsageDescription 或追踪授权弹窗调用 | SDK 只引入未初始化 |

## 权限用途说明（PRM）

| 规则 | 级别 | 判定 |
|---|---|---|
| PRM-01 | 必拒 | 用了相机、相册、定位、麦克风、语音识别、通讯录、日历、蓝牙、面容 ID、健康、运动、本地网络、NFC、音乐库、家庭、Siri、追踪，但对应的 `NS…UsageDescription` 一个都没有。会闪退的会写明「会闪退」 |
| PRM-02 | 高危 | 用途说明是空的、TODO / 占位 / test，或太短（中文少于 6 个字、英文少于 16 个字符） |
| PRM-03 | 提醒 | 只有「需要访问你的 xx」，没有「用于 / 用来 / 为了 / to / for」这类用途词 |
| PRM-04 | 提醒 | 中文 App，权限说明全是英文，也没有 zh 的 InfoPlist.strings / .xcstrings |

常见误报：
- **不需要权限的选图**：PHPicker / PhotosPicker 选图本来就不需要相册权限，扫描器也不会把它当成用了相册。
- **只保存图片**：只保存图片时，写 NSPhotoLibraryAddUsageDescription 就够了。

## 后台（BG）

| 规则 | 级别 | 判定 |
|---|---|---|
| BG-01 | 高危 | UIBackgroundModes 里声明了某个模式，代码里找不到对应证据（audio↔播放器或音频会话，location↔后台定位，fetch↔BGAppRefreshTask，processing↔BGProcessingTask，remote-notification↔注册推送……） |
| BG-02 | 必拒 | 用了 BGTaskScheduler 却没有 BGTaskSchedulerPermittedIdentifiers；或者注册时写死的标识不在列表里（标识写在常量里时查不到，要人工看） |

## 账号（ACC）

| 规则 | 级别 | 判定 | 常见误报 |
|---|---|---|---|
| ACC-01 | 必拒 | 有第三方登录（Google、Facebook、微信、QQ、微博、抖音、Kakao、LINE……），没有通过 Apple 登录 | 第三方登录只用于绑定、分享，不是登录；只用于企业或教育账号 |
| ACC-02 | 必拒 | 有注册（代码或界面文字），没有注销或删除账号 | 注销做在网页上：苹果要求 App 内能发起，网页需要从 App 里直接跳过去 |
| ACC-03 | 提醒 | 有登录 → 提醒准备演示账号 | — |

## 付费（PAY）

| 规则 | 级别 | 判定 | 常见误报 |
|---|---|---|---|
| PAY-01 | 必拒 | 用了内购（StoreKit 购买接口、RevenueCat、Adapty、react-native-iap……），找不到恢复购买 | 只卖消耗型商品（金币）时恢复购买不是必须的，但仍建议加 |
| PAY-02 | 高危 | 有订阅，缺服务条款或隐私政策链接 | 链接写在服务端下发的文案里 |
| PAY-03 | 高危 | 有订阅，界面文字里没有「自动续订 / 随时取消 / auto-renew」 | 用了 SubscriptionStoreView 的系统文案 |
| PAY-04 | 高危 | 有外部支付（Stripe、PayPal、支付宝、微信支付……），没有内购 | 卖的是实物或线下服务 |
| PAY-05 | 提醒 | 界面里引导去官网或网页购买 | 美国区允许外链购买（需按苹果要求展示） |

只用 `import StoreKit` 弹评分框（requestReview）不算内购。

## AI

| 规则 | 级别 | 判定 |
|---|---|---|
| AI-01 | 高危 | App 或它的服务端调用了第三方大模型（OpenAI、Anthropic、Gemini、DeepSeek、通义/百炼、豆包/火山方舟、Kimi、智谱、文心、混元、MiniMax……，或 chat/completions 这类接口），界面里找不到告知或同意文字 |
| AI-02 | 提醒 | 有 AI 生成内容或用户发布内容，找不到举报、屏蔽或内容审核 |
| CN-01 | 高危 | 中国区检查打开 + 有生成式 AI → 需要备案或登记信息 |
| CN-02 | 高危 | 中国区检查打开 + 有生成式 AI + 界面里没有「AI 生成」标识 |

设备上的模型（Apple Foundation Models、Core ML）不发到第三方，不算 AI-01。

## 网络与残留（NET、BLD）

| 规则 | 级别 | 判定 | 常见误报 |
|---|---|---|---|
| NET-01 | 必拒 | 正式代码里有 localhost、127.0.0.1、10.0.2.2、局域网 IP、ngrok / trycloudflare 隧道 | 地址放在 DEBUG 分支里：已自动排除 |
| NET-02 | 高危 | Info.plist 或 app.json 里 NSAllowsArbitraryLoads = true | 浏览器类 App 有正当理由，要在审核备注里说明 |
| NET-03 | 提醒 | 代码里有 http:// 外网地址（已排除 w3.org、apple.com 等 XML 命名空间） | 只是展示用的链接文字 |
| NET-04 | 高危 | 代码里有线上密钥格式（OpenAI / Anthropic / Stripe live / AWS / 阿里云 LTAI / 腾讯云 AKID / GitHub / Slack / 私钥） | 写着 your、example、xxxx 的占位已排除；Firebase 配置里的公开 Key 不算泄露 |
| BLD-01 | 必拒 | Swift/ObjC 里出现 UIWebView | 只出现在注释里：已排除 |
| BLD-02 | 高危 | 用下划线开头的私有方法名做反射、读 statusBar、LSApplicationWorkspace | — |
| BLD-03 | 高危 | 界面文字里有 lorem ipsum、占位文字、测试数据；代码里有 skipLogin / bypassPaywall / forceVip 这类开关 | — |
| BLD-04 | 提醒 | 界面里有「敬请期待 / 即将上线 / 正在开发中 / coming soon」 | 文案在服务端控制、审核时不显示 |
| BLD-05 | 提醒 | 界面里有 Beta、测试版、内测版、TestFlight | — |
| BLD-06 | 提醒 | 界面里提到安卓、Google Play、应用宝、华为应用市场等 | 跨平台代码里只在安卓端显示的文字 |

## 配置（CFG）

| 规则 | 级别 | 判定 |
|---|---|---|
| CFG-01 | 卡点 | 没有 ITSAppUsesNonExemptEncryption（Info.plist、构建设置、app.json 的 usesNonExemptEncryption 都算） |
| CFG-02 | 提醒 | 没有启动屏配置（Expo 和 Flutter 会自动生成，不报） |
| CFG-03 | 卡点 | TARGETED_DEVICE_FAMILY 含 iPad，但 iPad 不支持全部四个方向，也没有 UIRequiresFullScreen |
| CFG-04 | 卡点 | AppIcon 里没有 1024×1024 大图，或者大图尺寸不对，或者带 Alpha 通道（深色和着色变体除外） |

## Google Play 和国内安卓（GP）

| 规则 | 级别 | 判定 |
|---|---|---|
| GP-01 | 高危 | targetSdk 低于 Play 当前要求（脚本里的 PLAY_MIN_TARGET，每年 8 月底 +1，以 Play 后台为准） |
| GP-02 | 高危 | 声明了要在 Play 后台填声明的权限：所有文件、查询全部应用、安装应用、后台定位、短信和通话记录、精确闹钟、全屏通知、照片和视频、无障碍、各类前台服务 |
| GP-03 | 高危 | 用了 specialUse 前台服务，清单里没有 PROPERTY_SPECIAL_USE_FGS_SUBTYPE |
| GP-04 | 提醒 | 申请悬浮窗权限：国内商店常要求先说明用途 |
| GP-05 | 提醒 | usesCleartextTraffic="true" |

## 商店文案（META，加 --meta 时检查）

| 规则 | 级别 | 判定 |
|---|---|---|
| META-01 | 卡点 | 名称、副标题 > 30 个字符，关键词 > 100 个，推广文本 > 170 个，描述 > 4000 个 |
| META-02 | 高危 | 提到安卓、Google Play 等其他平台 |
| META-03 | 提醒 | #1、No.1、第一、最好、顶级、国家级这类说法（中国区还涉及广告法极限词） |
| META-04 | 高危 | 隐私政策或技术支持链接缺失，或不是 https |
| META-05 | 高危 | 名称或副标题里写了免费、限免、价格 |

fastlane 目录：`<语言>/name.txt`、`subtitle.txt`、`keywords.txt`、`description.txt`、`promotional_text.txt`、`privacy_url.txt`、`support_url.txt`。JSON 文件可以是单语言 `{"name": …}`，也可以按语言分组 `{"zh-Hans": {…}, "en-US": {…}}`。

## 维护

- **新规则**：在 `RULES` 表加一条，在 `SIGNALS` 加特征，在 `run_rules` 里写判定；然后在 `tests/` 里各加一个会报和不会报的小项目。
- **每年要更新的数值**：Play 的 targetSdk 要求（PLAY_MIN_TARGET）、苹果新增的理由码（RR_CODES）、苹果新增的权限键（PERMISSIONS）。
