# 震动：满分过一课（perfectLessonComplete）

- 感觉：8 段，带持续震动，一共 2 秒
- 适合：一课全对、零失误
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.perfectLessonComplete()`。
- 不想装库：用 `kit/haptics/perfectLessonComplete.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .perfectLessonComplete())

// 需要的时候：
haptics.playHaptic(option: .perfectLessonComplete())

// 页面消失时释放
haptics.tearDownHaptic(option: .perfectLessonComplete())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 满分过一课：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val perfectLessonCompleteTimings = longArrayOf(25, 125, 20, 55, 25, 60, 25, 55, 25, 50, 30, 55, 25, 25, 170, 305, 635, 135, 135, 25)
private val perfectLessonCompleteAmps = intArrayOf(221, 0, 102, 0, 119, 0, 136, 0, 136, 0, 153, 0, 170, 0, 85, 119, 153, 119, 85, 51)

fun playPerfectLessonComplete(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(perfectLessonCompleteTimings, perfectLessonCompleteAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(perfectLessonCompleteTimings, perfectLessonCompleteAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(perfectLessonCompleteTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 满分过一课：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const perfectLessonCompleteSeq = [
  [0, 'heavy'], [150, 'light'], [229, 'light'], [310, 'medium'], [390, 'medium'], [470, 'medium'],
  [550, 'medium'], [600, 'light'], [679, 'light'], [759, 'light'], [839, 'medium'], [919, 'medium'],
  [999, 'medium'], [1079, 'medium'], [1160, 'medium'], [1240, 'medium'], [1320, 'medium'], [1400, 'medium'],
  [1480, 'medium'], [1560, 'medium'], [1640, 'medium'], [1720, 'medium'], [1800, 'light'], [1880, 'light'],
  [1960, 'light']
]

function playPerfectLessonComplete() {
  perfectLessonCompleteSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
