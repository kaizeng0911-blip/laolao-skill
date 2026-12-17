# 震动：经验+按量（xpGainDynamic）

- 感觉：5 段，带持续震动，一共 260 毫秒
- 适合：按拿到的经验多少震不同强度
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.xpGainDynamic(xpAmount: 50)`。
- 不想装库：用 `kit/haptics/xpGainDynamic.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .xpGainDynamic(xpAmount: 50))

// 需要的时候：
haptics.playHaptic(option: .xpGainDynamic(xpAmount: 50))

// 页面消失时释放
haptics.tearDownHaptic(option: .xpGainDynamic(xpAmount: 50))
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 经验+按量：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val xpGainDynamicTimings = longArrayOf(25, 45, 30, 25, 35, 25, 35, 25)
private val xpGainDynamicAmps = intArrayOf(170, 0, 17, 68, 34, 85, 34, 102)

fun playXpGainDynamic(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(xpGainDynamicTimings, xpGainDynamicAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(xpGainDynamicTimings, xpGainDynamicAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(xpGainDynamicTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 经验+按量：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const xpGainDynamicSeq = [
  [0, 'medium'], [100, 'light'], [160, 'light'], [210, 'light']
]

function playXpGainDynamic() {
  xpGainDynamicSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
