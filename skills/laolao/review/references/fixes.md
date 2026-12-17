# 修法模板

只在用户同意修的条目上用。文案里的「功能名」「用途」要换成这个 App 的真实情况，不知道就问。

## 隐私清单 PrivacyInfo.xcprivacy（PRV-01 / 02 / 03）

Xcode：File → New → File → App Privacy，勾选 App 的 target。只写代码里**真的用到**的类别：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
  <key>NSPrivacyTracking</key><false/>
  <key>NSPrivacyTrackingDomains</key><array/>
  <key>NSPrivacyCollectedDataTypes</key><array/>
  <key>NSPrivacyAccessedAPITypes</key>
  <array>
    <dict>
      <key>NSPrivacyAccessedAPIType</key><string>NSPrivacyAccessedAPICategoryUserDefaults</string>
      <key>NSPrivacyAccessedAPITypeReasons</key><array><string>CA92.1</string></array>
    </dict>
    <dict>
      <key>NSPrivacyAccessedAPIType</key><string>NSPrivacyAccessedAPICategoryFileTimestamp</string>
      <key>NSPrivacyAccessedAPITypeReasons</key><array><string>C617.1</string></array>
    </dict>
  </array>
</dict>
</plist>
```

理由码对照（选最贴切的，可以多选）：

| 类别 | 理由码 | 什么时候用 |
|---|---|---|
| UserDefaults | CA92.1 | 只读写本 App 自己的设置（最常见） |
| | 1C8F.1 | 和同一个 App Group 里的 App、小组件共享 |
| | C56D.1 | 第三方 SDK 封装 UserDefaults 给 App 用 |
| | AC6B.1 | 读取设备管理（MDM）下发的配置 |
| FileTimestamp | C617.1 | 读本 App 容器、App Group、CloudKit 容器里文件的时间（缓存清理常用） |
| | DDA9.1 | 把文件时间显示给用户看 |
| | 3B52.1 | 用户主动选中的文件（文件选择器） |
| | 0A2A.1 | 第三方 SDK 封装 |
| SystemBootTime | 35F9.1 | 计算两个事件之间过了多久 |
| | 8FFB.1 | 算出 App 内事件的绝对时间 |
| | 3D61.1 | 用户主动提交的问题报告 |
| DiskSpace | E174.1 | 写文件前检查空间够不够 |
| | 85F4.1 | 把剩余空间显示给用户看 |
| | 7D9E.1 | 用户主动提交的问题报告 |
| | B728.1 | 健康研究类 App |
| ActiveKeyboards | 54BD.1 | 根据当前键盘调整界面 |
| | 3EC4.1 | 本身是自定义键盘 App |

Expo：写在 `app.json` → `expo.ios.privacyManifests.NSPrivacyAccessedAPITypes`，结构相同。

## 权限用途说明（PRM-01 / 02 / 03 / 04）

写法：**在哪个功能里 + 用来做什么 + 对用户的好处**。中文 App 要同时有中文。

| 键 | 中文例句 | 英文例句 |
|---|---|---|
| NSMicrophoneUsageDescription | 长按说话时用麦克风录下你的声音，用来识别你说的单词。 | Used to record your voice while you hold the talk button, so the app can recognize the words you say. |
| NSSpeechRecognitionUsageDescription | 把你说的话转成文字，用来判断发音和回答对不对。 | Turns your speech into text to check your pronunciation and answers. |
| NSCameraUsageDescription | 拍下书页上的单词，自动加入你的生词本。 | Takes photos of book pages to add words to your vocabulary list. |
| NSPhotoLibraryAddUsageDescription | 把你生成的学习卡片保存到相册。 | Saves the study cards you create to your photo library. |
| NSLocationWhenInUseUsageDescription | 显示你附近的自习室。 | Shows study rooms near you. |
| NSUserTrackingUsageDescription | 用于衡量广告效果，不会出售你的个人信息。 | Used to measure ad performance. We never sell your personal data. |

中文放在 `zh-Hans.lproj/InfoPlist.strings`：

```
"NSMicrophoneUsageDescription" = "长按说话时用麦克风录下你的声音，用来识别你说的单词。";
```

或者 Xcode 15 以后的 `InfoPlist.xcstrings`（在 String Catalog 里给每个键加中文）。

## 出口合规（CFG-01）

只用 HTTPS、系统自带的加密：

```xml
<key>ITSAppUsesNonExemptEncryption</key><false/>
```

Expo：`"ios": { "config": { "usesNonExemptEncryption": false } }`。自己实现了加密算法的，不能直接写 false，要先问清楚。

## iPad 方向（CFG-03）

二选一：
- 不上 iPad：Build Settings → Targeted Device Family 改成 `iPhone`（TARGETED_DEVICE_FAMILY = 1）。
- 上 iPad：加 `UISupportedInterfaceOrientations~ipad`，四个方向都写上。

## 图标透明通道（CFG-04）

```bash
python3 -c "from PIL import Image; im=Image.open('icon-1024.png').convert('RGBA'); bg=Image.new('RGB', im.size, (255,255,255)); bg.paste(im, mask=im.split()[3]); bg.save('icon-1024.png')"
```

底色按图标设计换，别默认白色；改完看一眼。

## 后台任务（BG-01 / BG-02）

- 没在用的后台模式：从 Info.plist 的 UIBackgroundModes 里删掉。
- 用了 BGTaskScheduler：把每个 `register(forTaskWithIdentifier:)` 的标识都写进 `BGTaskSchedulerPermittedIdentifiers`。
- BGAppRefreshTask 只需要 `fetch`；BGProcessingTask 才需要 `processing`。

## 恢复购买（PAY-01）

StoreKit 2：

```swift
Button("恢复购买") {
    Task { try? await AppStore.sync() }
}
```

RevenueCat：`Purchases.shared.restorePurchases()`。放在付费页底部或设置页，要看得见，不要藏进二级菜单。

## 订阅页（PAY-02 / PAY-03）

购买按钮附近必须有：价格和周期（例：¥18 / 月）、试用规则、「到期自动续订，可随时在系统设置中取消」，还有两个链接：服务条款（可用苹果标准 EULA `https://www.apple.com/legal/internet-services/itunes/dev/stdeula/`）和隐私政策。

## 注销账号（ACC-02）

设置页 →「注销账号」→ 二次确认 → 调用服务端删除账号和数据 → 退出到未登录状态。用了「通过 Apple 登录」的，服务端还要调用苹果的 token 撤销接口。删哪些数据、保留多久，要问用户。

## AI 告知（AI-01）和 AI 标识（CN-02）

第一次使用 AI 功能前弹一次，用户同意后记住：

> 这个功能会把你输入的文字和语音识别结果发送给「服务商名」的大模型来生成回复。不会发送你的账号信息。是否继续？〔同意并继续〕〔不用了〕

隐私政策里同样写明服务商和数据用途。中国区在每条 AI 回复旁标注「AI 生成」（文字、图片、语音都要）。

## 开发地址和密钥（NET-01 / NET-04）

```swift
#if DEBUG
let baseURL = URL(string: "http://localhost:8787")!
#else
let baseURL = URL(string: "https://api.example.com")!
#endif
```

密钥：先去服务商后台作废，再把调用挪到自己的服务器（App 里只放你自己服务器的地址）。
