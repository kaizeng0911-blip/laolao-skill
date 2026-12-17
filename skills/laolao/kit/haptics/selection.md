# 震动：选择切换（selection）

- 感觉：系统震动，一共 30 毫秒
- 适合：滚轮、选项、刻度每换一格
- 系统自带的基础震动，不用装库。

## iOS（SwiftUI）

```swift
import UIKit

// 选择切换：系统自带的震动，不用装任何库
let generator = UISelectionFeedbackGenerator()
generator.prepare()          // 页面出现时先准备好，第一次震不会慢半拍
// 需要的时候：
generator.selectionChanged()
```

## 安卓（Jetpack Compose）

```kotlin
// 选择切换：系统自带的震动，不需要权限
view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)

// Jetpack Compose 里用 LocalView.current 拿到 view：
// val view = LocalView.current
// view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
```

## 微信小程序

```js
// 选择切换
wx.vibrateShort({ type: 'light' })
```
