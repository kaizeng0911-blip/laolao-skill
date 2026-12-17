# 震动：庆祝烟花（celebrationBurst）

- 感觉：10 下，一共 920 毫秒
- 适合：撒花、放烟花
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.celebrationBurst()`。
- 不想装库：用 `kit/haptics/celebrationBurst.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .celebrationBurst())

// 需要的时候：
haptics.playHaptic(option: .celebrationBurst())

// 页面消失时释放
haptics.tearDownHaptic(option: .celebrationBurst())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 庆祝烟花：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val celebrationBurstTimings = longArrayOf(25, 75, 25, 75, 25, 75, 25, 75, 25, 75, 25, 75, 25, 75, 25, 75, 25, 75, 25)
private val celebrationBurstAmps = intArrayOf(136, 0, 102, 0, 187, 0, 136, 0, 119, 0, 204, 0, 102, 0, 119, 0, 204, 0, 187)

fun playCelebrationBurst(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(celebrationBurstTimings, celebrationBurstAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(celebrationBurstTimings, celebrationBurstAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(celebrationBurstTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 庆祝烟花：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const celebrationBurstSeq = [
  [0, 'medium'], [100, 'light'], [200, 'medium'], [300, 'medium'], [400, 'medium'], [500, 'heavy'],
  [600, 'light'], [700, 'medium'], [800, 'heavy'], [900, 'medium']
]

function playCelebrationBurst() {
  celebrationBurstSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
