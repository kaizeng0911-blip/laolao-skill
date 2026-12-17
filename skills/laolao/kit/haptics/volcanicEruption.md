# 震动：火山喷发（volcanicEruption）

- 感觉：8 段，带持续震动，一共 3.5 秒
- 适合：火山爆发
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.volcanicEruption()`。
- 不想装库：用 `kit/haptics/volcanicEruption.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .volcanicEruption())

// 需要的时候：
haptics.playHaptic(option: .volcanicEruption())

// 页面消失时释放
haptics.tearDownHaptic(option: .volcanicEruption())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 火山喷发：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val volcanicEruptionTimings = longArrayOf(800, 25, 75, 100, 25, 140, 145, 90, 25, 100, 275, 25, 35, 40, 300, 25, 180, 1100)
private val volcanicEruptionAmps = intArrayOf(136, 255, 0, 102, 221, 136, 102, 136, 221, 153, 119, 221, 119, 85, 170, 221, 170, 85)

fun playVolcanicEruption(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(volcanicEruptionTimings, volcanicEruptionAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(volcanicEruptionTimings, volcanicEruptionAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(volcanicEruptionTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 火山喷发：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const volcanicEruptionSeq = [
  [0, 'medium'], [80, 'medium'], [160, 'medium'], [240, 'medium'], [320, 'medium'], [400, 'medium'],
  [480, 'medium'], [560, 'medium'], [640, 'medium'], [720, 'medium'], [800, 'heavy'], [900, 'light'],
  [980, 'heavy'], [1060, 'medium'], [1140, 'medium'], [1220, 'light'], [1300, 'medium'], [1380, 'heavy'],
  [1460, 'medium'], [1540, 'medium'], [1620, 'light'], [1700, 'medium'], [1780, 'heavy'], [1860, 'light'],
  [1940, 'medium'], [2020, 'medium'], [2100, 'medium'], [2180, 'heavy'], [2260, 'medium'], [2340, 'medium'],
  [2400, 'light'], [2480, 'light'], [2560, 'light'], [2640, 'light'], [2720, 'light'], [2800, 'light'],
  [2880, 'light'], [2960, 'light'], [3040, 'light'], [3120, 'light'], [3200, 'light'], [3280, 'light'],
  [3360, 'light'], [3440, 'light']
]

function playVolcanicEruption() {
  volcanicEruptionSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
