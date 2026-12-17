# 震动：使用提示（hintActivation）

- 感觉：3 段，带持续震动，一共 300 毫秒
- 适合：点了提示
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.hintActivation()`。
- 不想装库：用 `kit/haptics/hintActivation.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .hintActivation())

// 需要的时候：
haptics.playHaptic(option: .hintActivation())

// 页面消失时释放
haptics.tearDownHaptic(option: .hintActivation())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 使用提示：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val hintActivationTimings = longArrayOf(150, 20, 15, 15, 105)
private val hintActivationAmps = intArrayOf(51, 153, 51, 0, 34)

fun playHintActivation(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(hintActivationTimings, hintActivationAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(hintActivationTimings, hintActivationAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(hintActivationTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 使用提示：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const hintActivationSeq = [
  [0, 'light'], [80, 'light'], [150, 'medium'], [200, 'light'], [280, 'light']
]

function playHintActivation() {
  hintActivationSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
