# 震动：弹簧一跳（boing）

- 感觉：2 段，带持续震动，一共 265 毫秒
- 适合：弹簧、果冻弹一下
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.boing()`。
- 不想装库：用 `kit/haptics/boing.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .boing())

// 需要的时候：
haptics.playHaptic(option: .boing())

// 页面消失时释放
haptics.tearDownHaptic(option: .boing())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 弹簧一跳：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val boingTimings = longArrayOf(45, 30, 35, 45, 50, 50)
private val boingAmps = intArrayOf(204, 170, 136, 102, 68, 34)

fun playBoing(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(boingTimings, boingAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(boingTimings, boingAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(boingTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 弹簧一跳：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const boingSeq = [
  [0, 'heavy'], [95, 'medium'], [175, 'light']
]

function playBoing() {
  boingSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
