# 震动：强烈地震（intenseEarthquake）

- 感觉：11 段，带持续震动，一共 2.5 秒
- 适合：剧烈晃动
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.intenseEarthquake()`。
- 不想装库：用 `kit/haptics/intenseEarthquake.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .intenseEarthquake())

// 需要的时候：
haptics.playHaptic(option: .intenseEarthquake())

// 页面消失时释放
haptics.tearDownHaptic(option: .intenseEarthquake())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 强烈地震：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val intenseEarthquakeTimings = longArrayOf(305, 95, 30, 50, 20, 25, 35, 35, 40, 15, 25, 125, 25, 30, 95, 25, 125, 25, 75, 50, 25, 125, 25, 125, 25, 30, 95, 805)
private val intenseEarthquakeAmps = intArrayOf(85, 0, 153, 187, 221, 255, 204, 170, 136, 170, 255, 187, 255, 170, 204, 255, 187, 255, 187, 153, 255, 136, 255, 221, 255, 221, 0, 136)

fun playIntenseEarthquake(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(intenseEarthquakeTimings, intenseEarthquakeAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(intenseEarthquakeTimings, intenseEarthquakeAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(intenseEarthquakeTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 强烈地震：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const intenseEarthquakeSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [400, 'medium'], [480, 'heavy'],
  [560, 'medium'], [640, 'heavy'], [720, 'heavy'], [799, 'heavy'], [879, 'heavy'], [950, 'heavy'],
  [1039, 'heavy'], [1100, 'heavy'], [1200, 'medium'], [1250, 'heavy'], [1360, 'medium'], [1400, 'heavy'],
  [1440, 'heavy'], [1520, 'heavy'], [1700, 'medium'], [1780, 'medium'], [1860, 'medium'], [1940, 'medium'],
  [2020, 'medium'], [2100, 'medium'], [2180, 'medium'], [2260, 'medium'], [2340, 'medium'], [2420, 'medium']
]

function playIntenseEarthquake() {
  intenseEarthquakeSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
