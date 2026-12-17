# 震动：超级连击（ultraCombo）

- 感觉：16 段，带持续震动，一共 3 秒
- 适合：超长连击
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.ultraCombo()`。
- 不想装库：用 `kit/haptics/ultraCombo.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .ultraCombo())

// 需要的时候：
haptics.playHaptic(option: .ultraCombo())

// 页面消失时释放
haptics.tearDownHaptic(option: .ultraCombo())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 超级连击：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val ultraComboTimings = longArrayOf(25, 175, 25, 125, 25, 125, 25, 120, 25, 130, 25, 125, 25, 120, 25, 130, 25, 125, 25, 120, 25, 130, 25, 120, 25, 130, 500, 25, 20, 460)
private val ultraComboAmps = intArrayOf(204, 0, 153, 0, 170, 0, 170, 0, 153, 0, 170, 0, 187, 0, 204, 0, 221, 0, 204, 0, 204, 0, 255, 0, 204, 0, 170, 255, 0, 153)

fun playUltraCombo(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(ultraComboTimings, ultraComboAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(ultraComboTimings, ultraComboAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(ultraComboTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 超级连击：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const ultraComboSeq = [
  [0, 'heavy'], [200, 'medium'], [350, 'medium'], [500, 'medium'], [649, 'medium'], [800, 'medium'],
  [950, 'heavy'], [1099, 'heavy'], [1250, 'heavy'], [1400, 'heavy'], [1549, 'heavy'], [1700, 'heavy'],
  [1849, 'heavy'], [2000, 'medium'], [2080, 'medium'], [2160, 'medium'], [2240, 'medium'], [2320, 'medium'],
  [2400, 'medium'], [2480, 'heavy'], [2550, 'medium'], [2630, 'medium'], [2710, 'medium'], [2790, 'medium'],
  [2870, 'medium'], [2950, 'medium']
]

function playUltraCombo() {
  ultraComboSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
