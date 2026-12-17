# 震动：学完一课（lessonComplete）

- 感觉：3 段，带持续震动，一共 870 毫秒
- 适合：一课结束
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.lessonComplete()`。
- 不想装库：用 `kit/haptics/lessonComplete.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .lessonComplete())

// 需要的时候：
haptics.playHaptic(option: .lessonComplete())

// 页面消失时释放
haptics.tearDownHaptic(option: .lessonComplete())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 学完一课：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val lessonCompleteTimings = longArrayOf(25, 75, 325, 240, 135, 50, 25)
private val lessonCompleteAmps = intArrayOf(170, 0, 34, 68, 34, 0, 204)

fun playLessonComplete(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(lessonCompleteTimings, lessonCompleteAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(lessonCompleteTimings, lessonCompleteAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(lessonCompleteTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 学完一课：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const lessonCompleteSeq = [
  [0, 'medium'], [100, 'light'], [180, 'light'], [260, 'light'], [340, 'light'], [420, 'light'],
  [500, 'light'], [580, 'light'], [659, 'light'], [739, 'light'], [850, 'heavy']
]

function playLessonComplete() {
  lessonCompleteSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
