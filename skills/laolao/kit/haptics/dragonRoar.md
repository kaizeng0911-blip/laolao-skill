# 震动：龙吼（dragonRoar）

- 感觉：8 段，带持续震动，一共 2 秒
- 适合：巨龙咆哮
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.dragonRoar()`。
- 不想装库：用 `kit/haptics/dragonRoar.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .dragonRoar())

// 需要的时候：
haptics.playHaptic(option: .dragonRoar())

// 页面消失时释放
haptics.tearDownHaptic(option: .dragonRoar())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 龙吼：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val dragonRoarTimings = longArrayOf(500, 25, 720, 230, 25, 5, 200, 95, 205)
private val dragonRoarAmps = intArrayOf(102, 255, 204, 170, 136, 170, 221, 0, 85)

fun playDragonRoar(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(dragonRoarTimings, dragonRoarAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(dragonRoarTimings, dragonRoarAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(dragonRoarTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 龙吼：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const dragonRoarSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'heavy'], [580, 'medium'], [659, 'heavy'], [739, 'heavy'], [819, 'heavy'], [899, 'heavy'],
  [979, 'heavy'], [1059, 'heavy'], [1140, 'medium'], [1200, 'medium'], [1300, 'medium'], [1380, 'medium'],
  [1460, 'medium'], [1500, 'medium'], [1540, 'heavy'], [1620, 'heavy'], [1800, 'light'], [1880, 'light'],
  [1960, 'light']
]

function playDragonRoar() {
  dragonRoarSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
