# 震动：凤凰重生（phoenixRebirth）

- 感觉：8 段，带持续震动，一共 2.52 秒
- 适合：复活
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.phoenixRebirth()`。
- 不想装库：用 `kit/haptics/phoenixRebirth.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .phoenixRebirth())

// 需要的时候：
haptics.playHaptic(option: .phoenixRebirth())

// 页面消失时释放
haptics.tearDownHaptic(option: .phoenixRebirth())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 凤凰重生：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val phoenixRebirthTimings = longArrayOf(505, 20, 275, 360, 440, 25, 75, 805, 20)
private val phoenixRebirthAmps = intArrayOf(170, 102, 0, 17, 51, 255, 0, 187, 153)

fun playPhoenixRebirth(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(phoenixRebirthTimings, phoenixRebirthAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(phoenixRebirthTimings, phoenixRebirthAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(phoenixRebirthTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 凤凰重生：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const phoenixRebirthSeq = [
  [0, 'medium'], [80, 'medium'], [160, 'medium'], [240, 'medium'], [320, 'medium'], [400, 'medium'],
  [480, 'medium'], [880, 'light'], [960, 'light'], [1040, 'light'], [1120, 'light'], [1200, 'light'],
  [1280, 'light'], [1360, 'light'], [1440, 'light'], [1520, 'light'], [1600, 'heavy'], [1700, 'heavy'],
  [1780, 'medium'], [1860, 'heavy'], [1940, 'heavy'], [2000, 'heavy'], [2100, 'heavy'], [2180, 'heavy'],
  [2250, 'heavy'], [2340, 'heavy'], [2420, 'heavy'], [2500, 'medium']
]

function playPhoenixRebirth() {
  phoenixRebirthSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
