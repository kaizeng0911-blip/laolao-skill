# 震动：次元裂缝（dimensionalRift）

- 感觉：10 段，带持续震动，一共 2.42 秒
- 适合：空间撕开
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.dimensionalRift()`。
- 不想装库：用 `kit/haptics/dimensionalRift.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .dimensionalRift())

// 需要的时候：
haptics.playHaptic(option: .dimensionalRift())

// 页面消失时释放
haptics.tearDownHaptic(option: .dimensionalRift())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 次元裂缝：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val dimensionalRiftTimings = longArrayOf(25, 125, 20, 130, 25, 120, 25, 230, 25, 75, 735, 205, 55, 75, 125, 5, 25, 175, 25, 175, 25)
private val dimensionalRiftAmps = intArrayOf(136, 0, 153, 0, 170, 0, 204, 0, 221, 0, 85, 119, 85, 119, 153, 119, 153, 0, 153, 0, 153)

fun playDimensionalRift(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(dimensionalRiftTimings, dimensionalRiftAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(dimensionalRiftTimings, dimensionalRiftAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(dimensionalRiftTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 次元裂缝：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const dimensionalRiftSeq = [
  [0, 'medium'], [150, 'medium'], [300, 'medium'], [449, 'heavy'], [700, 'heavy'], [800, 'light'],
  [880, 'light'], [960, 'light'], [1040, 'light'], [1120, 'light'], [1200, 'light'], [1280, 'light'],
  [1380, 'light'], [1460, 'light'], [1540, 'light'], [1620, 'medium'], [1700, 'light'], [1780, 'light'],
  [1860, 'medium'], [1940, 'medium'], [2000, 'medium'], [2200, 'medium'], [2400, 'medium']
]

function playDimensionalRift() {
  dimensionalRiftSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
