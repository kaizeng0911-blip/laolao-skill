# 震动：时间暂停（timeFreeze）

- 感觉：8 段，带持续震动，一共 2.5 秒
- 适合：时间停止
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.timeFreeze()`。
- 不想装库：用 `kit/haptics/timeFreeze.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .timeFreeze())

// 需要的时候：
haptics.playHaptic(option: .timeFreeze())

// 页面消失时释放
haptics.tearDownHaptic(option: .timeFreeze())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 时间暂停：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val timeFreezeTimings = longArrayOf(200, 25, 175, 25, 80, 95, 25, 275, 25, 75, 670, 265, 70, 95, 25, 75, 305)
private val timeFreezeAmps = intArrayOf(102, 136, 102, 170, 102, 0, 204, 0, 255, 0, 34, 0, 17, 0, 204, 0, 136)

fun playTimeFreeze(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(timeFreezeTimings, timeFreezeAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(timeFreezeTimings, timeFreezeAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(timeFreezeTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 时间暂停：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const timeFreezeSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [200, 'medium'], [240, 'light'], [320, 'light'],
  [400, 'medium'], [480, 'light'], [600, 'heavy'], [900, 'heavy'], [1000, 'light'], [1080, 'light'],
  [1160, 'light'], [1240, 'light'], [1320, 'light'], [1400, 'light'], [2100, 'heavy'], [2200, 'medium'],
  [2280, 'medium'], [2360, 'medium'], [2440, 'medium']
]

function playTimeFreeze() {
  timeFreezeSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
