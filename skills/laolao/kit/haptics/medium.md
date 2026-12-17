# 震动：中等（medium）

- 感觉：系统震动，一共 30 毫秒
- 适合：开始一个动作、打开面板
- 系统自带的基础震动，不用装库。

## iOS（SwiftUI）

```swift
import UIKit

// 中等：系统自带的震动，不用装任何库
let generator = UIImpactFeedbackGenerator(style: .medium)
generator.prepare()          // 页面出现时先准备好，第一次震不会慢半拍
// 需要的时候：
generator.impactOccurred()
```

## 安卓（Jetpack Compose）

```kotlin
// 中等：系统自带的震动，不需要权限
view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)

// Jetpack Compose 里用 LocalView.current 拿到 view：
// val view = LocalView.current
// view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
```

## 微信小程序

```js
// 中等
wx.vibrateShort({ type: 'medium' })
```
