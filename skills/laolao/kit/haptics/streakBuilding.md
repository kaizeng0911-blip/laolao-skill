# 震动：连续打卡增加（streakBuilding）

- 感觉：7 段，带持续震动，一共 1 秒
- 适合：连续天数又多一天
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.streakBuilding(streakCount: 7)`。
- 不想装库：用 `kit/haptics/streakBuilding.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .streakBuilding(streakCount: 7))

// 需要的时候：
haptics.playHaptic(option: .streakBuilding(streakCount: 7))

// 页面消失时释放
haptics.tearDownHaptic(option: .streakBuilding(streakCount: 7))
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 连续打卡增加：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val streakBuildingTimings = longArrayOf(25, 125, 20, 30, 50, 25, 75, 25, 75, 25, 75, 25, 430)
private val streakBuildingAmps = intArrayOf(170, 0, 85, 0, 34, 85, 51, 102, 34, 119, 51, 119, 51)

fun playStreakBuilding(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(streakBuildingTimings, streakBuildingAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(streakBuildingTimings, streakBuildingAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(streakBuildingTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 连续打卡增加：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const streakBuildingSeq = [
  [0, 'medium'], [150, 'light'], [200, 'light'], [250, 'light'], [350, 'light'], [440, 'light'],
  [520, 'medium'], [600, 'light'], [679, 'light'], [759, 'light'], [839, 'light'], [919, 'light']
]

function playStreakBuilding() {
  streakBuildingSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
