# 震动：陨石坠落（meteorImpact）

- 感觉：8 段，带持续震动，一共 3 秒
- 适合：陨石砸下来
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.meteorImpact()`。
- 不想装库：用 `kit/haptics/meteorImpact.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .meteorImpact())

// 需要的时候：
haptics.playHaptic(option: .meteorImpact())

// 页面消失时释放
haptics.tearDownHaptic(option: .meteorImpact())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 陨石坠落：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val meteorImpactTimings = longArrayOf(365, 470, 165, 25, 75, 25, 75, 200, 25, 275, 25, 275, 25, 110, 70, 800)
private val meteorImpactAmps = intArrayOf(17, 51, 85, 255, 0, 204, 0, 102, 170, 85, 153, 51, 136, 17, 0, 136)

fun playMeteorImpact(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(meteorImpactTimings, meteorImpactAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(meteorImpactTimings, meteorImpactAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(meteorImpactTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 陨石坠落：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const meteorImpactSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'light'], [560, 'light'], [640, 'light'], [720, 'light'], [799, 'light'], [879, 'light'],
  [959, 'light'], [1000, 'heavy'], [1100, 'heavy'], [1200, 'light'], [1280, 'light'], [1360, 'light'],
  [1400, 'medium'], [1440, 'light'], [1520, 'light'], [1600, 'light'], [1680, 'medium'], [1760, 'light'],
  [1840, 'light'], [1920, 'light'], [2000, 'medium'], [2240, 'medium'], [2300, 'medium'], [2400, 'medium'],
  [2480, 'medium'], [2560, 'medium'], [2640, 'medium'], [2720, 'medium'], [2800, 'medium'], [2880, 'medium'],
  [2960, 'medium']
]

function playMeteorImpact() {
  meteorImpactSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
