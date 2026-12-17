# 震动：火箭发射（rocketLaunch）

- 感觉：6 段，带持续震动，一共 3 秒
- 适合：倒数后升空
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.rocketLaunch()`。
- 不想装库：用 `kit/haptics/rocketLaunch.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .rocketLaunch())

// 需要的时候：
haptics.playHaptic(option: .rocketLaunch())

// 页面消失时释放
haptics.tearDownHaptic(option: .rocketLaunch())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 火箭发射：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val rocketLaunchTimings = longArrayOf(25, 275, 25, 275, 25, 375, 25, 100, 200, 150, 25, 25, 430, 50, 1000)
private val rocketLaunchAmps = intArrayOf(136, 0, 136, 0, 136, 0, 221, 102, 136, 170, 204, 255, 204, 170, 204)

fun playRocketLaunch(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(rocketLaunchTimings, rocketLaunchAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(rocketLaunchTimings, rocketLaunchAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(rocketLaunchTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 火箭发射：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const rocketLaunchSeq = [
  [0, 'medium'], [300, 'medium'], [600, 'medium'], [1000, 'heavy'], [1080, 'medium'], [1160, 'medium'],
  [1240, 'medium'], [1320, 'medium'], [1400, 'medium'], [1480, 'heavy'], [1560, 'heavy'], [1640, 'heavy'],
  [1720, 'heavy'], [1800, 'medium'], [1880, 'medium'], [1960, 'medium'], [2040, 'heavy'], [2120, 'heavy'],
  [2200, 'heavy'], [2280, 'heavy'], [2360, 'heavy'], [2440, 'heavy'], [2520, 'heavy'], [2600, 'heavy'],
  [2680, 'heavy'], [2760, 'heavy'], [2840, 'heavy'], [2920, 'heavy']
]

function playRocketLaunch() {
  rocketLaunchSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
