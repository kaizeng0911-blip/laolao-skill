# 震动：越来越强（buildUp）

- 感觉：一段持续震动，一共 2 秒
- 适合：蓄力、气氛逐渐升高
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.buildUp()`。
- 不想装库：用 `kit/haptics/buildUp.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .buildUp())

// 需要的时候：
haptics.playHaptic(option: .buildUp())

// 页面消失时释放
haptics.tearDownHaptic(option: .buildUp())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 越来越强：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val buildUpTimings = longArrayOf(200, 1670, 135)
private val buildUpAmps = intArrayOf(0, 17, 51)

fun playBuildUp(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(buildUpTimings, buildUpAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(buildUpTimings, buildUpAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(buildUpTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 越来越强：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const buildUpSeq = [
  [879, 'light'], [959, 'light'], [1039, 'light'], [1119, 'light'], [1200, 'light'], [1280, 'light'],
  [1360, 'light'], [1440, 'light'], [1520, 'light'], [1600, 'light'], [1680, 'light'], [1760, 'light'],
  [1840, 'light'], [1920, 'light']
]

function playBuildUp() {
  buildUpSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
