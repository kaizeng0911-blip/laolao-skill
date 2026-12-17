# 震动：连续 7 天（streakMilestone7Days）

- 感觉：8 段，带持续震动，一共 1 秒
- 适合：连续一周
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.streakMilestone7Days()`。
- 不想装库：用 `kit/haptics/streakMilestone7Days.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .streakMilestone7Days())

// 需要的时候：
haptics.playHaptic(option: .streakMilestone7Days())

// 页面消失时释放
haptics.tearDownHaptic(option: .streakMilestone7Days())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 连续 7 天：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val streakMilestone7DaysTimings = longArrayOf(25, 70, 30, 70, 25, 80, 25, 70, 30, 70, 25, 80, 25, 75, 305)
private val streakMilestone7DaysAmps = intArrayOf(153, 0, 153, 0, 153, 0, 153, 0, 153, 0, 153, 0, 153, 0, 136)

fun playStreakMilestone7Days(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(streakMilestone7DaysTimings, streakMilestone7DaysAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(streakMilestone7DaysTimings, streakMilestone7DaysAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(streakMilestone7DaysTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 连续 7 天：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const streakMilestone7DaysSeq = [
  [0, 'medium'], [99, 'medium'], [199, 'medium'], [300, 'medium'], [399, 'medium'], [499, 'medium'],
  [600, 'medium'], [700, 'medium'], [779, 'medium'], [859, 'medium'], [939, 'medium']
]

function playStreakMilestone7Days() {
  streakMilestone7DaysSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
