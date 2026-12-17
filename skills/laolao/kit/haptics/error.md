# 震动：失败（error）

- 感觉：系统震动，一共 290 毫秒
- 适合：操作失败、密码错误
- 系统自带的基础震动，不用装库。

## iOS（SwiftUI）

```swift
import UIKit

// 失败：系统自带的震动，不用装任何库
let generator = UINotificationFeedbackGenerator()
generator.prepare()          // 页面出现时先准备好，第一次震不会慢半拍
// 需要的时候：
generator.notificationOccurred(.error)
```

## 安卓（Jetpack Compose）

```kotlin
// 失败：系统自带的震动，不需要权限
view.performHapticFeedback(HapticFeedbackConstants.REJECT)

// Jetpack Compose 里用 LocalView.current 拿到 view：
// val view = LocalView.current
// view.performHapticFeedback(HapticFeedbackConstants.REJECT)
```

## 微信小程序

```js
// 失败
wx.vibrateShort({ type: 'heavy' })
```
