# 震动：铅笔书写（pencilWrite）

- 感觉：9 段，带持续震动，一共 400 毫秒
- 适合：手写、画画时的笔触
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.pencilWrite()`。
- 不想装库：用 `kit/haptics/pencilWrite.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .pencilWrite())

// 需要的时候：
haptics.playHaptic(option: .pencilWrite())

// 页面消失时释放
haptics.tearDownHaptic(option: .pencilWrite())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 铅笔书写：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val pencilWriteTimings = longArrayOf(290, 25, 35, 25, 30)
private val pencilWriteAmps = intArrayOf(51, 85, 34, 68, 34)

fun playPencilWrite(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(pencilWriteTimings, pencilWriteAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(pencilWriteTimings, pencilWriteAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(pencilWriteTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 铅笔书写：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const pencilWriteSeq = [
  [-5, 'light'], [59, 'light'], [104, 'light'], [160, 'light'], [240, 'light'], [291, 'light'],
  [353, 'light']
]

function playPencilWrite() {
  pencilWriteSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
