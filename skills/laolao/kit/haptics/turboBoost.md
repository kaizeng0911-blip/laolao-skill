# 震动：涡轮加速（turboBoost）

- 感觉：3 段，带持续震动，一共 1.5 秒
- 适合：氮气加速、冲刺
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.turboBoost()`。
- 不想装库：用 `kit/haptics/turboBoost.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .turboBoost())

// 需要的时候：
haptics.playHaptic(option: .turboBoost())

// 页面消失时释放
haptics.tearDownHaptic(option: .turboBoost())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 涡轮加速：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val turboBoostTimings = longArrayOf(10, 240, 195, 25, 25, 405, 595, 10)
private val turboBoostAmps = intArrayOf(0, 17, 51, 221, 0, 170, 136, 102)

fun playTurboBoost(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(turboBoostTimings, turboBoostAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(turboBoostTimings, turboBoostAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(turboBoostTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 涡轮加速：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const turboBoostSeq = [
  [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'], [449, 'heavy'], [499, 'medium'],
  [580, 'medium'], [659, 'medium'], [739, 'medium'], [819, 'medium'], [899, 'medium'], [979, 'medium'],
  [1059, 'medium'], [1140, 'medium'], [1220, 'medium'], [1300, 'medium'], [1380, 'medium'], [1460, 'light']
]

function playTurboBoost() {
  turboBoostSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
