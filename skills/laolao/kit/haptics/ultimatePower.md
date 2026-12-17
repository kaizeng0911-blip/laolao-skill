# 震动：终极大招（ultimatePower）

- 感觉：12 段，带持续震动，一共 3 秒
- 适合：最强技能
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.ultimatePower()`。
- 不想装库：用 `kit/haptics/ultimatePower.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .ultimatePower())

// 需要的时候：
haptics.playHaptic(option: .ultimatePower())

// 页面消失时释放
haptics.tearDownHaptic(option: .ultimatePower())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 终极大招：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val ultimatePowerTimings = longArrayOf(100, 25, 175, 25, 175, 25, 275, 25, 125, 55, 800, 95, 25, 275, 805)
private val ultimatePowerAmps = intArrayOf(17, 153, 34, 187, 51, 204, 0, 255, 221, 187, 221, 0, 170, 0, 136)

fun playUltimatePower(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(ultimatePowerTimings, ultimatePowerAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(ultimatePowerTimings, ultimatePowerAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(ultimatePowerTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 终极大招：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const ultimatePowerSeq = [
  [0, 'light'], [80, 'medium'], [160, 'light'], [240, 'light'], [300, 'medium'], [400, 'light'],
  [480, 'heavy'], [800, 'heavy'], [880, 'heavy'], [960, 'heavy'], [1040, 'heavy'], [1120, 'heavy'],
  [1200, 'heavy'], [1280, 'heavy'], [1360, 'heavy'], [1400, 'medium'], [1440, 'heavy'], [1520, 'heavy'],
  [1600, 'heavy'], [1650, 'heavy'], [1760, 'heavy'], [1900, 'medium'], [2200, 'medium'], [2280, 'medium'],
  [2360, 'medium'], [2440, 'medium'], [2520, 'medium'], [2600, 'medium'], [2680, 'medium'], [2760, 'medium'],
  [2840, 'medium'], [2920, 'medium']
]

function playUltimatePower() {
  ultimatePowerSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
