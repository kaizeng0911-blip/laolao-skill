# 震动：冰刺（iceShard）

- 感觉：8 段，带持续震动，一共 1.5 秒
- 适合：冰系技能
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.iceShard()`。
- 不想装库：用 `kit/haptics/iceShard.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .iceShard())

// 需要的时候：
haptics.playHaptic(option: .iceShard())

// 页面消失时释放
haptics.tearDownHaptic(option: .iceShard())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 冰刺：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val iceShardTimings = longArrayOf(205, 45, 25, 25, 25, 55, 25, 50, 30, 55, 25, 55, 25, 55, 805)
private val iceShardAmps = intArrayOf(153, 0, 221, 0, 170, 0, 170, 0, 170, 0, 170, 0, 170, 0, 85)

fun playIceShard(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(iceShardTimings, iceShardAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(iceShardTimings, iceShardAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(iceShardTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 冰刺：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const iceShardSeq = [
  [0, 'medium'], [80, 'medium'], [160, 'medium'], [250, 'heavy'], [300, 'medium'], [380, 'medium'],
  [459, 'medium'], [540, 'medium'], [620, 'medium'], [700, 'light'], [779, 'light'], [859, 'light'],
  [939, 'light'], [1019, 'light'], [1099, 'light'], [1180, 'light'], [1260, 'light'], [1340, 'light'],
  [1420, 'light']
]

function playIceShard() {
  iceShardSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
