# 震动：火焰爆发（fireBurst）

- 感觉：6 段，带持续震动，一共 1 秒
- 适合：火系技能
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.fireBurst()`。
- 不想装库：用 `kit/haptics/fireBurst.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .fireBurst())

// 需要的时候：
haptics.playHaptic(option: .fireBurst())

// 页面消失时释放
haptics.tearDownHaptic(option: .fireBurst())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 火焰爆发：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val fireBurstTimings = longArrayOf(25, 25, 65, 90, 150, 95, 50, 105, 40, 105, 50, 205)
private val fireBurstAmps = intArrayOf(170, 0, 204, 170, 204, 119, 0, 102, 0, 51, 0, 51)

fun playFireBurst(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(fireBurstTimings, fireBurstAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(fireBurstTimings, fireBurstAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(fireBurstTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 火焰爆发：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const fireBurstSeq = [
  [0, 'medium'], [50, 'heavy'], [130, 'medium'], [210, 'heavy'], [290, 'heavy'], [350, 'medium'],
  [430, 'medium'], [500, 'light'], [580, 'light'], [649, 'light'], [729, 'light'], [800, 'light'],
  [880, 'light'], [960, 'light']
]

function playFireBurst() {
  fireBurstSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
