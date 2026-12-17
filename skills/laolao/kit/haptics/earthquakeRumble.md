# 震动：大地轰鸣（earthquakeRumble）

- 感觉：8 段，带持续震动，一共 2.5 秒
- 适合：土系技能、地面震动
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.earthquakeRumble()`。
- 不想装库：用 `kit/haptics/earthquakeRumble.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .earthquakeRumble())

// 需要的时候：
haptics.playHaptic(option: .earthquakeRumble())

// 页面消失时释放
haptics.tearDownHaptic(option: .earthquakeRumble())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 大地轰鸣：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val earthquakeRumbleTimings = longArrayOf(300, 75, 730, 95, 105, 1200)
private val earthquakeRumbleAmps = intArrayOf(102, 204, 238, 0, 102, 136)

fun playEarthquakeRumble(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(earthquakeRumbleTimings, earthquakeRumbleAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(earthquakeRumbleTimings, earthquakeRumbleAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(earthquakeRumbleTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 大地轰鸣：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const earthquakeRumbleSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [300, 'heavy'], [380, 'heavy'],
  [460, 'heavy'], [540, 'heavy'], [620, 'heavy'], [700, 'heavy'], [779, 'heavy'], [850, 'heavy'],
  [939, 'heavy'], [1000, 'heavy'], [1200, 'light'], [1280, 'light'], [1360, 'medium'], [1440, 'medium'],
  [1520, 'medium'], [1600, 'medium'], [1680, 'medium'], [1760, 'medium'], [1840, 'medium'], [1920, 'medium'],
  [2000, 'medium'], [2080, 'medium'], [2160, 'medium'], [2240, 'medium'], [2320, 'medium'], [2400, 'medium'],
  [2480, 'medium']
]

function playEarthquakeRumble() {
  earthquakeRumbleSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
