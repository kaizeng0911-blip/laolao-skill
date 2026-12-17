# 震动：地震（specialEarthquake）

- 感觉：5 段，带持续震动，一共 2.5 秒
- 适合：画面摇晃
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.specialEarthquake()`。
- 不想装库：用 `kit/haptics/specialEarthquake.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .specialEarthquake())

// 需要的时候：
haptics.playHaptic(option: .specialEarthquake())

// 页面消失时释放
haptics.tearDownHaptic(option: .specialEarthquake())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 地震：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val specialEarthquakeTimings = longArrayOf(270, 230, 25, 475, 25, 475, 25, 350, 125, 25, 120, 190, 170)
private val specialEarthquakeAmps = intArrayOf(34, 68, 204, 85, 204, 68, 204, 68, 102, 204, 102, 68, 34)

fun playSpecialEarthquake(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(specialEarthquakeTimings, specialEarthquakeAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(specialEarthquakeTimings, specialEarthquakeAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(specialEarthquakeTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 地震：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const specialEarthquakeSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'heavy'], [560, 'light'], [640, 'light'], [720, 'light'], [799, 'light'], [879, 'light'],
  [959, 'light'], [1000, 'heavy'], [1119, 'light'], [1200, 'light'], [1280, 'light'], [1360, 'light'],
  [1440, 'light'], [1500, 'heavy'], [1600, 'light'], [1680, 'light'], [1760, 'light'], [1840, 'light'],
  [1920, 'light'], [2000, 'heavy'], [2080, 'light'], [2160, 'light'], [2240, 'light'], [2320, 'light'],
  [2400, 'light']
]

function playSpecialEarthquake() {
  specialEarthquakeSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
