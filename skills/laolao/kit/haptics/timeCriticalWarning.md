# 震动：时间快到了（timeCriticalWarning）

- 感觉：6 段，带持续震动，一共 800 毫秒
- 适合：倒计时最后几秒
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.timeCriticalWarning()`。
- 不想装库：用 `kit/haptics/timeCriticalWarning.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .timeCriticalWarning())

// 需要的时候：
haptics.playHaptic(option: .timeCriticalWarning())

// 页面消失时释放
haptics.tearDownHaptic(option: .timeCriticalWarning())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 时间快到了：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val timeCriticalWarningTimings = longArrayOf(25, 105, 25, 110, 25, 110, 25, 105, 25, 250)
private val timeCriticalWarningAmps = intArrayOf(102, 17, 136, 34, 170, 34, 187, 51, 221, 68)

fun playTimeCriticalWarning(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(timeCriticalWarningTimings, timeCriticalWarningAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(timeCriticalWarningTimings, timeCriticalWarningAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(timeCriticalWarningTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 时间快到了：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const timeCriticalWarningSeq = [
  [0, 'light'], [80, 'light'], [133, 'medium'], [240, 'medium'], [320, 'light'], [400, 'heavy'],
  [480, 'light'], [533, 'heavy'], [640, 'light'], [720, 'light']
]

function playTimeCriticalWarning() {
  timeCriticalWarningSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
