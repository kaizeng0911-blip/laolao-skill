# 震动：进度条涨满（progressBarFill）

- 感觉：2 段，带持续震动，一共 770 毫秒
- 适合：进度条一路走满
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.progressBarFill()`。
- 不想装库：用 `kit/haptics/progressBarFill.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .progressBarFill())

// 需要的时候：
haptics.playHaptic(option: .progressBarFill())

// 页面消失时释放
haptics.tearDownHaptic(option: .progressBarFill())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 进度条涨满：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val progressBarFillTimings = longArrayOf(705, 45, 25)
private val progressBarFillAmps = intArrayOf(85, 0, 153)

fun playProgressBarFill(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(progressBarFillTimings, progressBarFillAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(progressBarFillTimings, progressBarFillAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(progressBarFillTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 进度条涨满：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const progressBarFillSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'light'], [560, 'light'], [640, 'light'], [750, 'medium']
]

function playProgressBarFill() {
  progressBarFillSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
