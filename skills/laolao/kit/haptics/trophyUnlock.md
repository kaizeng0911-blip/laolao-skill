# 震动：解锁奖杯（trophyUnlock）

- 感觉：5 段，带持续震动，一共 1.8 秒
- 适合：拿到奖杯
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.trophyUnlock()`。
- 不想装库：用 `kit/haptics/trophyUnlock.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .trophyUnlock())

// 需要的时候：
haptics.playHaptic(option: .trophyUnlock())

// 页面消失时释放
haptics.tearDownHaptic(option: .trophyUnlock())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 解锁奖杯：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val trophyUnlockTimings = longArrayOf(25, 175, 25, 225, 25, 225, 25, 275, 805)
private val trophyUnlockAmps = intArrayOf(170, 0, 204, 0, 204, 0, 204, 0, 102)

fun playTrophyUnlock(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(trophyUnlockTimings, trophyUnlockAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(trophyUnlockTimings, trophyUnlockAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(trophyUnlockTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 解锁奖杯：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const trophyUnlockSeq = [
  [0, 'medium'], [200, 'heavy'], [450, 'heavy'], [700, 'heavy'], [1000, 'light'], [1080, 'light'],
  [1160, 'light'], [1240, 'light'], [1320, 'light'], [1400, 'light'], [1480, 'light'], [1560, 'light'],
  [1640, 'light'], [1720, 'light']
]

function playTrophyUnlock() {
  trophyUnlockSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
