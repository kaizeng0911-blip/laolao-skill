# 震动：成功（success）

- 感觉：系统震动，一共 120 毫秒
- 适合：保存成功、完成任务
- 系统自带的基础震动，不用装库。

## iOS（SwiftUI）

```swift
import UIKit

// 成功：系统自带的震动，不用装任何库
let generator = UINotificationFeedbackGenerator()
generator.prepare()          // 页面出现时先准备好，第一次震不会慢半拍
// 需要的时候：
generator.notificationOccurred(.success)
```

## 安卓（Jetpack Compose）

```kotlin
// 成功：系统自带的震动，不需要权限
view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)

// Jetpack Compose 里用 LocalView.current 拿到 view：
// val view = LocalView.current
// view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
```

## 微信小程序

```js
// 成功
wx.vibrateShort({ type: 'medium' })
```
