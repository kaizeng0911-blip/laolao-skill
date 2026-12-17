# 震动：连续 100 天（streakMilestone100Days）

- 感觉：12 段，带持续震动，一共 2 秒
- 适合：连续 100 天的大庆祝
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.streakMilestone100Days()`。
- 不想装库：用 `kit/haptics/streakMilestone100Days.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .streakMilestone100Days())

// 需要的时候：
haptics.playHaptic(option: .streakMilestone100Days())

// 页面消失时释放
haptics.tearDownHaptic(option: .streakMilestone100Days())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 连续 100 天：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val streakMilestone100DaysTimings = longArrayOf(25, 175, 25, 95, 25, 95, 25, 95, 25, 90, 30, 95, 25, 90, 25, 100, 25, 90, 25, 100, 25, 295, 45, 70, 210, 35, 30, 15)
private val streakMilestone100DaysAmps = intArrayOf(255, 0, 136, 0, 136, 0, 136, 0, 153, 0, 153, 0, 170, 0, 170, 0, 187, 0, 187, 0, 204, 0, 119, 153, 187, 153, 119, 85)

fun playStreakMilestone100Days(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(streakMilestone100DaysTimings, streakMilestone100DaysAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(streakMilestone100DaysTimings, streakMilestone100DaysAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(streakMilestone100DaysTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 连续 100 天：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const streakMilestone100DaysSeq = [
  [0, 'heavy'], [200, 'medium'], [320, 'medium'], [440, 'medium'], [560, 'medium'], [679, 'medium'],
  [800, 'medium'], [919, 'medium'], [1040, 'medium'], [1160, 'medium'], [1280, 'heavy'], [1600, 'medium'],
  [1680, 'medium'], [1760, 'medium'], [1840, 'heavy'], [1920, 'medium']
]

function playStreakMilestone100Days() {
  streakMilestone100DaysSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
