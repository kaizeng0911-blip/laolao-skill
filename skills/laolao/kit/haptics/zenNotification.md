# 震动：安静提醒（zenNotification）

- 感觉：2 段，带持续震动，一共 1.2 秒
- 适合：不打扰的提醒
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.zenNotification()`。
- 不想装库：用 `kit/haptics/zenNotification.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .zenNotification())

// 需要的时候：
haptics.playHaptic(option: .zenNotification())

// 页面消失时释放
haptics.tearDownHaptic(option: .zenNotification())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 安静提醒：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val zenNotificationTimings = longArrayOf(25, 25, 1155)
private val zenNotificationAmps = intArrayOf(102, 0, 51)

fun playZenNotification(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(zenNotificationTimings, zenNotificationAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(zenNotificationTimings, zenNotificationAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(zenNotificationTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 安静提醒：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const zenNotificationSeq = [
  [0, 'light'], [50, 'light'], [130, 'light'], [210, 'light'], [290, 'light'], [370, 'light'],
  [450, 'light'], [530, 'light'], [610, 'light'], [690, 'light'], [769, 'light'], [849, 'light'],
  [929, 'light'], [1009, 'light'], [1089, 'light'], [1170, 'light']
]

function playZenNotification() {
  zenNotificationSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
