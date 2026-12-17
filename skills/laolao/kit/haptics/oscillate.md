# 震动：来回摆动（oscillate）

- 感觉：2 段，带持续震动，一共 3 秒
- 适合：钟摆、波浪
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.oscillate()`。
- 不想装库：用 `kit/haptics/oscillate.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .oscillate())

// 需要的时候：
haptics.playHaptic(option: .oscillate())

// 页面消失时释放
haptics.tearDownHaptic(option: .oscillate())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 来回摆动：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val oscillateTimings = longArrayOf(835, 665, 670, 665)
private val oscillateAmps = intArrayOf(136, 102, 68, 34)

fun playOscillate(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(oscillateTimings, oscillateAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(oscillateTimings, oscillateAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(oscillateTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 来回摆动：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const oscillateSeq = [
  [0, 'medium'], [80, 'medium'], [160, 'medium'], [240, 'medium'], [320, 'medium'], [400, 'medium'],
  [480, 'medium'], [560, 'medium'], [640, 'medium'], [720, 'medium'], [799, 'light'], [879, 'light'],
  [959, 'light'], [1039, 'light'], [1119, 'light'], [1200, 'light'], [1280, 'light'], [1360, 'light'],
  [1440, 'light'], [1520, 'light'], [1600, 'light'], [1680, 'light'], [1760, 'light'], [1840, 'light'],
  [1920, 'light'], [2000, 'light'], [2080, 'light'], [2160, 'light'], [2240, 'light'], [2320, 'light'],
  [2400, 'light'], [2480, 'light'], [2560, 'light']
]

function playOscillate() {
  oscillateSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
