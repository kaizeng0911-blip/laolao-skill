# 震动：连续 30 天（streakMilestone30Days）

- 感觉：5 段，带持续震动，一共 1.5 秒
- 适合：连续一个月
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.streakMilestone30Days()`。
- 不想装库：用 `kit/haptics/streakMilestone30Days.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .streakMilestone30Days())

// 需要的时候：
haptics.playHaptic(option: .streakMilestone30Days())

// 页面消失时释放
haptics.tearDownHaptic(option: .streakMilestone30Days())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 连续 30 天：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val streakMilestone30DaysTimings = longArrayOf(305, 45, 25, 175, 25, 175, 25, 25, 705)
private val streakMilestone30DaysAmps = intArrayOf(102, 0, 204, 0, 221, 0, 221, 0, 153)

fun playStreakMilestone30Days(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(streakMilestone30DaysTimings, streakMilestone30DaysAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(streakMilestone30DaysTimings, streakMilestone30DaysAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(streakMilestone30DaysTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 连续 30 天：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const streakMilestone30DaysSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [350, 'heavy'], [550, 'heavy'],
  [750, 'heavy'], [800, 'medium'], [880, 'medium'], [960, 'medium'], [1040, 'medium'], [1120, 'medium'],
  [1200, 'medium'], [1280, 'medium'], [1360, 'medium'], [1440, 'medium']
]

function playStreakMilestone30Days() {
  streakMilestone30DaysSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
