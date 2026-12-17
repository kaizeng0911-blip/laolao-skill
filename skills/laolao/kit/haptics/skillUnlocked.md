# 震动：解锁新技能（skillUnlocked）

- 感觉：2 段，带持续震动，一共 800 毫秒
- 适合：新内容开放
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.skillUnlocked()`。
- 不想装库：用 `kit/haptics/skillUnlocked.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .skillUnlocked())

// 需要的时候：
haptics.playHaptic(option: .skillUnlocked())

// 页面消失时释放
haptics.tearDownHaptic(option: .skillUnlocked())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 解锁新技能：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val skillUnlockedTimings = longArrayOf(25, 75, 705)
private val skillUnlockedAmps = intArrayOf(221, 0, 153)

fun playSkillUnlocked(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(skillUnlockedTimings, skillUnlockedAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(skillUnlockedTimings, skillUnlockedAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(skillUnlockedTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 解锁新技能：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const skillUnlockedSeq = [
  [0, 'heavy'], [100, 'medium'], [180, 'medium'], [260, 'medium'], [340, 'medium'], [420, 'medium'],
  [500, 'medium'], [580, 'medium'], [659, 'medium'], [739, 'medium']
]

function playSkillUnlocked() {
  skillUnlockedSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
