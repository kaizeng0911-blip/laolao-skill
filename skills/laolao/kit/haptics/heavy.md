# 震动：重（heavy）

- 感觉：系统震动，一共 30 毫秒
- 适合：重要确认、拖到底
- 系统自带的基础震动，不用装库。

## iOS（SwiftUI）

```swift
import UIKit

// 重：系统自带的震动，不用装任何库
let generator = UIImpactFeedbackGenerator(style: .heavy)
generator.prepare()          // 页面出现时先准备好，第一次震不会慢半拍
// 需要的时候：
generator.impactOccurred()
```

## 安卓（Jetpack Compose）

```kotlin
// 重：系统自带的震动，不需要权限
view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

// Jetpack Compose 里用 LocalView.current 拿到 view：
// val view = LocalView.current
// view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
```

## 微信小程序

```js
// 重
wx.vibrateShort({ type: 'heavy' })
```
