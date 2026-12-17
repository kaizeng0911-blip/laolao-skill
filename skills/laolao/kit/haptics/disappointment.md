# 震动：失望（disappointment）

- 感觉：2 段，带持续震动，一共 800 毫秒
- 适合：没抽中、遗憾
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.disappointment()`。
- 不想装库：用 `kit/haptics/disappointment.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .disappointment())

// 需要的时候：
haptics.playHaptic(option: .disappointment())

// 页面消失时释放
haptics.tearDownHaptic(option: .disappointment())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 失望：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val disappointmentTimings = longArrayOf(25, 75, 385, 210)
private val disappointmentAmps = intArrayOf(153, 0, 51, 17)

fun playDisappointment(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(disappointmentTimings, disappointmentAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(disappointmentTimings, disappointmentAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(disappointmentTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 失望：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const disappointmentSeq = [
  [0, 'medium'], [100, 'light'], [180, 'light'], [260, 'light'], [340, 'light'], [420, 'light'],
  [500, 'light']
]

function playDisappointment() {
  disappointmentSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
