# 震动：放松波浪（relaxationWave）

- 感觉：一段持续震动，一共 3 秒
- 适合：一波一波慢慢来
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.relaxationWave()`。
- 不想装库：用 `kit/haptics/relaxationWave.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .relaxationWave())

// 需要的时候：
haptics.playHaptic(option: .relaxationWave())

// 页面消失时释放
haptics.tearDownHaptic(option: .relaxationWave())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 放松波浪：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val relaxationWaveTimings = longArrayOf(3005)
private val relaxationWaveAmps = intArrayOf(17)

fun playRelaxationWave(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(relaxationWaveTimings, relaxationWaveAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(relaxationWaveTimings, relaxationWaveAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(relaxationWaveTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 放松波浪：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const relaxationWaveSeq = [
  [240, 'light'], [320, 'light'], [400, 'light'], [480, 'light'], [560, 'light'], [640, 'light'],
  [720, 'light'], [799, 'light'], [879, 'light'], [959, 'light'], [1039, 'light'], [1119, 'light'],
  [1200, 'light'], [1280, 'light'], [1680, 'light'], [1760, 'light'], [1840, 'light'], [1920, 'light'],
  [2000, 'light'], [2080, 'light'], [2160, 'light'], [2240, 'light'], [2320, 'light'], [2400, 'light'],
  [2480, 'light'], [2560, 'light'], [2640, 'light'], [2720, 'light'], [2800, 'light']
]

function playRelaxationWave() {
  relaxationWaveSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
