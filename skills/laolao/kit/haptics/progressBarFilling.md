# 震动：进度条涨一段（progressBarFilling）

- 感觉：13 段，带持续震动，一共 900 毫秒
- 适合：进度从一处涨到另一处
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.progressBarFilling(startPercent: 0.2, endPercent: 0.8)`。
- 不想装库：用 `kit/haptics/progressBarFilling.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .progressBarFilling(startPercent: 0.2, endPercent: 0.8))

// 需要的时候：
haptics.playHaptic(option: .progressBarFilling(startPercent: 0.2, endPercent: 0.8))

// 页面消失时释放
haptics.tearDownHaptic(option: .progressBarFilling(startPercent: 0.2, endPercent: 0.8))
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 进度条涨一段：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val progressBarFillingTimings = longArrayOf(25, 40, 25, 40, 25, 45, 25, 40, 25, 40, 25, 45, 25, 40, 25, 40, 25, 45, 25, 40, 25, 40, 25, 150)
private val progressBarFillingAmps = intArrayOf(51, 17, 51, 17, 51, 17, 51, 17, 68, 17, 68, 17, 68, 34, 68, 34, 68, 34, 68, 34, 68, 34, 68, 34)

fun playProgressBarFilling(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(progressBarFillingTimings, progressBarFillingAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(progressBarFillingTimings, progressBarFillingAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(progressBarFillingTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 进度条涨一段：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const progressBarFillingSeq = [
  [0, 'light'], [66, 'light'], [133, 'light'], [200, 'light'], [240, 'light'], [320, 'light'],
  [400, 'light'], [466, 'light'], [533, 'light'], [600, 'light'], [640, 'light'], [720, 'light'],
  [799, 'light'], [879, 'light']
]

function playProgressBarFilling() {
  progressBarFillingSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
