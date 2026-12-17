# 震动：雷暴（thunderStorm）

- 感觉：8 段，带持续震动，一共 2.5 秒
- 适合：雷雨、连环雷
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.thunderStorm()`。
- 不想装库：用 `kit/haptics/thunderStorm.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .thunderStorm())

// 需要的时候：
haptics.playHaptic(option: .thunderStorm())

// 页面消失时释放
haptics.tearDownHaptic(option: .thunderStorm())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 雷暴：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val thunderStormTimings = longArrayOf(505, 195, 25, 25, 205, 45, 25, 25, 205, 40, 25, 25, 205, 250, 110, 355, 60, 60, 120)
private val thunderStormAmps = intArrayOf(85, 0, 255, 0, 170, 0, 255, 0, 170, 0, 255, 0, 170, 0, 68, 102, 136, 170, 204)

fun playThunderStorm(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(thunderStormTimings, thunderStormAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(thunderStormTimings, thunderStormAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(thunderStormTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 雷暴：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const thunderStormSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'light'], [700, 'heavy'], [750, 'medium'], [830, 'medium'], [909, 'medium'], [1000, 'heavy'],
  [1050, 'medium'], [1130, 'medium'], [1210, 'medium'], [1299, 'heavy'], [1349, 'medium'], [1430, 'medium'],
  [1510, 'medium'], [1800, 'light'], [1880, 'light'], [1960, 'light'], [2040, 'light'], [2120, 'light'],
  [2200, 'light'], [2280, 'medium'], [2360, 'medium'], [2440, 'heavy']
]

function playThunderStorm() {
  thunderStormSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
