# 震动：连续 10 次（streakMilestone10）

- 感觉：4 段，带持续震动，一共 800 毫秒
- 适合：连续 10 次
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.streakMilestone10()`。
- 不想装库：用 `kit/haptics/streakMilestone10.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .streakMilestone10())

// 需要的时候：
haptics.playHaptic(option: .streakMilestone10())

// 页面消失时释放
haptics.tearDownHaptic(option: .streakMilestone10())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 连续 10 次：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val streakMilestone10Timings = longArrayOf(25, 215, 25, 215, 25, 50, 245)
private val streakMilestone10Amps = intArrayOf(136, 0, 153, 0, 170, 0, 102)

fun playStreakMilestone10(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(streakMilestone10Timings, streakMilestone10Amps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(streakMilestone10Timings, streakMilestone10Amps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(streakMilestone10Timings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 连续 10 次：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const streakMilestone10Seq = [
  [0, 'medium'], [240, 'medium'], [480, 'medium'], [559, 'light'], [639, 'light'], [719, 'light']
]

function playStreakMilestone10() {
  streakMilestone10Seq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
