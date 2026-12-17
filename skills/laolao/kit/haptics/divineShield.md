# 震动：神圣护盾（divineShield）

- 感觉：8 段，带持续震动，一共 1.5 秒
- 适合：开启护盾
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.divineShield()`。
- 不想装库：用 `kit/haptics/divineShield.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .divineShield())

// 需要的时候：
haptics.playHaptic(option: .divineShield())

// 页面消失时释放
haptics.tearDownHaptic(option: .divineShield())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 神圣护盾：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val divineShieldTimings = longArrayOf(25, 75, 25, 25, 150, 25, 25, 150, 25, 25, 155, 95, 705)
private val divineShieldAmps = intArrayOf(204, 0, 153, 0, 102, 153, 0, 102, 153, 0, 102, 0, 34)

fun playDivineShield(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(divineShieldTimings, divineShieldAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(divineShieldTimings, divineShieldAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(divineShieldTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 神圣护盾：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const divineShieldSeq = [
  [0, 'heavy'], [100, 'medium'], [150, 'light'], [230, 'light'], [300, 'medium'], [350, 'light'],
  [430, 'light'], [500, 'medium'], [550, 'light'], [630, 'light'], [800, 'light'], [880, 'light'],
  [960, 'light'], [1040, 'light'], [1120, 'light'], [1200, 'light'], [1280, 'light'], [1360, 'light'],
  [1440, 'light']
]

function playDivineShield() {
  divineShieldSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
