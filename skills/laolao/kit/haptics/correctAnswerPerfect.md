# 震动：答对·完美（correctAnswerPerfect）

- 感觉：3 段，带持续震动，一共 700 毫秒
- 适合：又快又准地答对
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.correctAnswerPerfect()`。
- 不想装库：用 `kit/haptics/correctAnswerPerfect.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .correctAnswerPerfect())

// 需要的时候：
haptics.playHaptic(option: .correctAnswerPerfect())

// 页面消失时释放
haptics.tearDownHaptic(option: .correctAnswerPerfect())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 答对·完美：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val correctAnswerPerfectTimings = longArrayOf(25, 75, 180, 220, 160, 20, 25)
private val correctAnswerPerfectAmps = intArrayOf(204, 0, 34, 68, 102, 0, 221)

fun playCorrectAnswerPerfect(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(correctAnswerPerfectTimings, correctAnswerPerfectAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(correctAnswerPerfectTimings, correctAnswerPerfectAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(correctAnswerPerfectTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 答对·完美：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const correctAnswerPerfectSeq = [
  [0, 'heavy'], [100, 'light'], [180, 'light'], [260, 'light'], [340, 'light'], [420, 'light'],
  [500, 'light'], [580, 'light'], [680, 'heavy']
]

function playCorrectAnswerPerfect() {
  correctAnswerPerfectSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
