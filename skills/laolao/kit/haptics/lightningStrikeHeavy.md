# 震动：重雷劈下（lightningStrikeHeavy）

- 感觉：3 段，带持续震动，一共 1.5 秒
- 适合：大招闪电、雷击落地
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.lightningStrikeHeavy()`。
- 不想装库：用 `kit/haptics/lightningStrikeHeavy.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .lightningStrikeHeavy())

// 需要的时候：
haptics.playHaptic(option: .lightningStrikeHeavy())

// 页面消失时释放
haptics.tearDownHaptic(option: .lightningStrikeHeavy())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 重雷劈下：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val lightningStrikeHeavyTimings = longArrayOf(25, 55, 25, 45, 430, 295, 285, 225, 120)
private val lightningStrikeHeavyAmps = intArrayOf(255, 0, 204, 0, 170, 136, 102, 68, 34)

fun playLightningStrikeHeavy(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(lightningStrikeHeavyTimings, lightningStrikeHeavyAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(lightningStrikeHeavyTimings, lightningStrikeHeavyAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(lightningStrikeHeavyTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 重雷劈下：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const lightningStrikeHeavySeq = [
  [0, 'heavy'], [80, 'heavy'], [150, 'medium'], [229, 'medium'], [310, 'medium'], [390, 'medium'],
  [470, 'medium'], [550, 'medium'], [630, 'medium'], [710, 'medium'], [789, 'medium'], [869, 'light'],
  [949, 'light'], [1029, 'light'], [1109, 'light'], [1190, 'light'], [1270, 'light'], [1350, 'light'],
  [1430, 'light']
]

function playLightningStrikeHeavy() {
  lightningStrikeHeavySeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
