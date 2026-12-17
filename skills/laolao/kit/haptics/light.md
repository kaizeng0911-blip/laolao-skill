# 震动：轻（light）

- 感觉：系统震动，一共 30 毫秒
- 适合：普通按键、开关
- 系统自带的基础震动，不用装库。

## iOS（SwiftUI）

```swift
import UIKit

// 轻：系统自带的震动，不用装任何库
let generator = UIImpactFeedbackGenerator(style: .light)
generator.prepare()          // 页面出现时先准备好，第一次震不会慢半拍
// 需要的时候：
generator.impactOccurred()
```

## 安卓（Jetpack Compose）

```kotlin
// 轻：系统自带的震动，不需要权限
view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

// Jetpack Compose 里用 LocalView.current 拿到 view：
// val view = LocalView.current
// view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
```

## 微信小程序

```js
// 轻
wx.vibrateShort({ type: 'light' })
```
