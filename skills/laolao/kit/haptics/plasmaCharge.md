# 震动：等离子蓄能（plasmaCharge）

- 感觉：8 段，带持续震动，一共 1.5 秒
- 适合：科幻武器充能
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.plasmaCharge()`。
- 不想装库：用 `kit/haptics/plasmaCharge.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .plasmaCharge())

// 需要的时候：
haptics.playHaptic(option: .plasmaCharge())

// 页面消失时释放
haptics.tearDownHaptic(option: .plasmaCharge())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 等离子蓄能：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val plasmaChargeTimings = longArrayOf(100, 25, 95, 25, 90, 30, 90, 30, 120, 95, 25, 160, 110, 10, 200, 300)
private val plasmaChargeAmps = intArrayOf(34, 153, 51, 153, 68, 153, 85, 153, 85, 0, 255, 204, 170, 136, 204, 85)

fun playPlasmaCharge(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(plasmaChargeTimings, plasmaChargeAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(plasmaChargeTimings, plasmaChargeAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(plasmaChargeTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 等离子蓄能：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const plasmaChargeSeq = [
  [0, 'light'], [80, 'medium'], [160, 'light'], [220, 'medium'], [320, 'medium'], [400, 'light'],
  [459, 'medium'], [560, 'light'], [700, 'heavy'], [779, 'heavy'], [859, 'medium'], [939, 'medium'],
  [1019, 'heavy'], [1099, 'heavy'], [1180, 'heavy'], [1280, 'light'], [1360, 'light'], [1440, 'light']
]

function playPlasmaCharge() {
  plasmaChargeSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
