# 震动：技能精通（skillMastery）

- 感觉：7 段，带持续震动，一共 1.5 秒
- 适合：一个技能学会了
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.skillMastery()`。
- 不想装库：用 `kit/haptics/skillMastery.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .skillMastery())

// 需要的时候：
haptics.playHaptic(option: .skillMastery())

// 页面消失时释放
haptics.tearDownHaptic(option: .skillMastery())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 技能精通：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val skillMasteryTimings = longArrayOf(25, 175, 25, 125, 25, 125, 25, 120, 25, 130, 25, 75, 130, 415, 60)
private val skillMasteryAmps = intArrayOf(221, 0, 136, 0, 153, 0, 170, 0, 187, 0, 204, 0, 68, 102, 68)

fun playSkillMastery(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(skillMasteryTimings, skillMasteryAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(skillMasteryTimings, skillMasteryAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(skillMasteryTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 技能精通：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const skillMasterySeq = [
  [0, 'heavy'], [200, 'medium'], [350, 'medium'], [500, 'medium'], [649, 'medium'], [800, 'heavy'],
  [900, 'light'], [980, 'light'], [1060, 'light'], [1140, 'medium'], [1220, 'medium'], [1300, 'light'],
  [1380, 'light'], [1460, 'light']
]

function playSkillMastery() {
  skillMasterySeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
