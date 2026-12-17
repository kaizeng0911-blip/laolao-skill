# 震动：无敌星（starPower）

- 感觉：11 段，带持续震动，一共 2 秒
- 适合：吃到无敌星
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.starPower()`。
- 不想装库：用 `kit/haptics/starPower.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .starPower())

// 需要的时候：
haptics.playHaptic(option: .starPower())

// 页面消失时释放
haptics.tearDownHaptic(option: .starPower())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 无敌星：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val starPowerTimings = longArrayOf(25, 75, 25, 75, 25, 75, 100, 25, 175, 25, 170, 5, 25, 175, 25, 280, 700)
private val starPowerAmps = intArrayOf(170, 0, 221, 0, 136, 0, 34, 187, 68, 204, 68, 34, 187, 51, 136, 51, 102)

fun playStarPower(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(starPowerTimings, starPowerAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(starPowerTimings, starPowerAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(starPowerTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 无敌星：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const starPowerSeq = [
  [0, 'medium'], [100, 'heavy'], [200, 'medium'], [300, 'light'], [380, 'medium'], [460, 'light'],
  [540, 'light'], [600, 'heavy'], [700, 'light'], [779, 'medium'], [859, 'light'], [939, 'light'],
  [1000, 'medium'], [1099, 'light'], [1180, 'light'], [1260, 'light'], [1340, 'light'], [1400, 'light'],
  [1500, 'light'], [1580, 'light'], [1660, 'light'], [1740, 'light'], [1820, 'light'], [1900, 'light'],
  [1980, 'light']
]

function playStarPower() {
  starPowerSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
