# 震动：无敌开启（invincibilityActivation）

- 感觉：8 段，带持续震动，一共 2 秒
- 适合：进入无敌
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.invincibilityActivation()`。
- 不想装库：用 `kit/haptics/invincibilityActivation.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .invincibilityActivation())

// 需要的时候：
haptics.playHaptic(option: .invincibilityActivation())

// 页面消失时释放
haptics.tearDownHaptic(option: .invincibilityActivation())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 无敌开启：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val invincibilityActivationTimings = longArrayOf(400, 25, 25, 115, 890, 200, 45, 305)
private val invincibilityActivationAmps = intArrayOf(136, 221, 0, 102, 136, 170, 0, 102)

fun playInvincibilityActivation(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(invincibilityActivationTimings, invincibilityActivationAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(invincibilityActivationTimings, invincibilityActivationAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(invincibilityActivationTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 无敌开启：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const invincibilityActivationSeq = [
  [0, 'medium'], [80, 'medium'], [160, 'medium'], [240, 'medium'], [320, 'medium'], [400, 'heavy'],
  [450, 'light'], [530, 'medium'], [600, 'medium'], [690, 'medium'], [769, 'medium'], [849, 'medium'],
  [899, 'medium'], [1009, 'medium'], [1089, 'medium'], [1170, 'medium'], [1250, 'medium'], [1330, 'medium'],
  [1410, 'medium'], [1490, 'medium'], [1570, 'medium'], [1700, 'light'], [1780, 'light'], [1860, 'light'],
  [1940, 'light']
]

function playInvincibilityActivation() {
  invincibilityActivationSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
