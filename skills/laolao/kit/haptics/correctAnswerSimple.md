# 震动：答对·简洁（correctAnswerSimple）

- 感觉：2 段，带持续震动，一共 250 毫秒
- 适合：答对一题，更短更轻
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.correctAnswerSimple()`。
- 不想装库：用 `kit/haptics/correctAnswerSimple.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .correctAnswerSimple())

// 需要的时候：
haptics.playHaptic(option: .correctAnswerSimple())

// 页面消失时释放
haptics.tearDownHaptic(option: .correctAnswerSimple())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 答对·简洁：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val correctAnswerSimpleTimings = longArrayOf(25, 230)
private val correctAnswerSimpleAmps = intArrayOf(136, 51)

fun playCorrectAnswerSimple(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(correctAnswerSimpleTimings, correctAnswerSimpleAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(correctAnswerSimpleTimings, correctAnswerSimpleAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(correctAnswerSimpleTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 答对·简洁：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const correctAnswerSimpleSeq = [
  [0, 'medium'], [100, 'light'], [180, 'light']
]

function playCorrectAnswerSimple() {
  correctAnswerSimpleSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
