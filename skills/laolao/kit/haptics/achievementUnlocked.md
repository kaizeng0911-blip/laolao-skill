# 震动：解锁成就（achievementUnlocked）

- 感觉：5 段，带持续震动，一共 1.2 秒
- 适合：拿到一个成就
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.achievementUnlocked()`。
- 不想装库：用 `kit/haptics/achievementUnlocked.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .achievementUnlocked())

// 需要的时候：
haptics.playHaptic(option: .achievementUnlocked())

// 页面消失时释放
haptics.tearDownHaptic(option: .achievementUnlocked())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 解锁成就：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val achievementUnlockedTimings = longArrayOf(25, 175, 25, 125, 25, 125, 25, 175, 505)
private val achievementUnlockedAmps = intArrayOf(255, 0, 204, 0, 153, 0, 102, 0, 102)

fun playAchievementUnlocked(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(achievementUnlockedTimings, achievementUnlockedAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(achievementUnlockedTimings, achievementUnlockedAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(achievementUnlockedTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 解锁成就：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const achievementUnlockedSeq = [
  [0, 'heavy'], [200, 'heavy'], [350, 'medium'], [500, 'light'], [700, 'light'], [779, 'light'],
  [859, 'light'], [939, 'light'], [1019, 'light'], [1099, 'light'], [1180, 'light']
]

function playAchievementUnlocked() {
  achievementUnlockedSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
