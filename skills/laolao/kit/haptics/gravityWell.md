# 震动：引力井（gravityWell）

- 感觉：9 段，带持续震动，一共 2 秒
- 适合：被吸进去
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.gravityWell()`。
- 不想装库：用 `kit/haptics/gravityWell.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .gravityWell())

// 需要的时候：
haptics.playHaptic(option: .gravityWell())

// 页面消失时释放
haptics.tearDownHaptic(option: .gravityWell())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 引力井：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val gravityWellTimings = longArrayOf(500, 100, 25, 175, 25, 175, 25, 175, 25, 280, 95, 25, 175, 205)
private val gravityWellAmps = intArrayOf(85, 51, 170, 68, 221, 102, 221, 119, 170, 136, 0, 136, 0, 255)

fun playGravityWell(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(gravityWellTimings, gravityWellAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(gravityWellTimings, gravityWellAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(gravityWellTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 引力井：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const gravityWellSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'light'], [580, 'medium'], [659, 'light'], [739, 'light'], [800, 'heavy'], [899, 'light'],
  [979, 'heavy'], [1059, 'medium'], [1140, 'medium'], [1200, 'medium'], [1300, 'medium'], [1380, 'medium'],
  [1460, 'medium'], [1600, 'medium'], [1800, 'heavy'], [1880, 'heavy'], [1960, 'heavy']
]

function playGravityWell() {
  gravityWellSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
