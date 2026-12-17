# 震动：橡皮擦（eraserUse）

- 感觉：7 段，带持续震动，一共 500 毫秒
- 适合：擦掉笔迹
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.eraserUse()`。
- 不想装库：用 `kit/haptics/eraserUse.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .eraserUse())

// 需要的时候：
haptics.playHaptic(option: .eraserUse())

// 页面消失时释放
haptics.tearDownHaptic(option: .eraserUse())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 橡皮擦：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val eraserUseTimings = longArrayOf(80, 25, 135, 25, 135, 25, 80)
private val eraserUseAmps = intArrayOf(85, 136, 68, 136, 68, 136, 68)

fun playEraserUse(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(eraserUseTimings, eraserUseAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(eraserUseTimings, eraserUseAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(eraserUseTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 橡皮擦：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const eraserUseSeq = [
  [0, 'light'], [80, 'medium'], [160, 'light'], [240, 'medium'], [320, 'light'], [400, 'medium'],
  [480, 'light']
]

function playEraserUse() {
  eraserUseSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
