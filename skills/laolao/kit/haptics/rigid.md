# 震动：硬轻点（rigid）

- 感觉：系统震动，一共 30 毫秒
- 适合：清脆的按下，像敲在硬板上
- 系统自带的基础震动，不用装库。

## iOS（SwiftUI）

```swift
import UIKit

// 硬轻点：系统自带的震动，不用装任何库
let generator = UIImpactFeedbackGenerator(style: .rigid)
generator.prepare()          // 页面出现时先准备好，第一次震不会慢半拍
// 需要的时候：
generator.impactOccurred()
```

## 安卓（Jetpack Compose）

```kotlin
// 硬轻点：系统自带的震动，不需要权限
view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)

// Jetpack Compose 里用 LocalView.current 拿到 view：
// val view = LocalView.current
// view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
```

## 微信小程序

```js
// 硬轻点
wx.vibrateShort({ type: 'medium' })
```
