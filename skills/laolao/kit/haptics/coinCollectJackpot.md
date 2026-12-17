# 震动：金币大奖（coinCollectJackpot）

- 感觉：15 段，带持续震动，一共 2 秒
- 适合：爆金币、中大奖
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.coinCollectJackpot()`。
- 不想装库：用 `kit/haptics/coinCollectJackpot.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .coinCollectJackpot())

// 需要的时候：
haptics.playHaptic(option: .coinCollectJackpot())

// 页面消失时释放
haptics.tearDownHaptic(option: .coinCollectJackpot())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 金币大奖：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val coinCollectJackpotTimings = longArrayOf(25, 40, 25, 40, 25, 45, 25, 40, 25, 40, 25, 45, 25, 40, 25, 40, 25, 45, 25, 40, 25, 40, 25, 45, 605, 95, 25, 25, 120, 120, 120, 95)
private val coinCollectJackpotAmps = intArrayOf(102, 0, 102, 0, 119, 0, 119, 0, 136, 0, 136, 0, 153, 0, 153, 0, 170, 0, 170, 0, 170, 0, 187, 0, 153, 0, 255, 0, 170, 136, 102, 68)

fun playCoinCollectJackpot(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(coinCollectJackpotTimings, coinCollectJackpotAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(coinCollectJackpotTimings, coinCollectJackpotAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(coinCollectJackpotTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 金币大奖：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const coinCollectJackpotSeq = [
  [0, 'light'], [66, 'light'], [133, 'medium'], [200, 'medium'], [266, 'medium'], [333, 'medium'],
  [400, 'medium'], [466, 'medium'], [533, 'medium'], [600, 'medium'], [666, 'medium'], [733, 'medium'],
  [800, 'medium'], [880, 'medium'], [960, 'medium'], [1040, 'medium'], [1120, 'medium'], [1200, 'medium'],
  [1280, 'medium'], [1360, 'medium'], [1500, 'heavy'], [1550, 'medium'], [1630, 'medium'], [1710, 'medium'],
  [1790, 'light'], [1870, 'light'], [1950, 'light']
]

function playCoinCollectJackpot() {
  coinCollectJackpotSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
