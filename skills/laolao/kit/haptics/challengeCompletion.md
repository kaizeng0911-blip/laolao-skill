# 震动：挑战完成（challengeCompletion）

- 感觉：5 段，带持续震动，一共 1.2 秒
- 适合：完成一个挑战
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.challengeCompletion(isPerfect: true)`。
- 不想装库：用 `kit/haptics/challengeCompletion.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .challengeCompletion(isPerfect: true))

// 需要的时候：
haptics.playHaptic(option: .challengeCompletion(isPerfect: true))

// 页面消失时释放
haptics.tearDownHaptic(option: .challengeCompletion(isPerfect: true))
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 挑战完成：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val challengeCompletionTimings = longArrayOf(25, 175, 25, 175, 25, 175, 25, 275, 225, 80)
private val challengeCompletionAmps = intArrayOf(153, 0, 187, 0, 204, 0, 238, 0, 119, 85)

fun playChallengeCompletion(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(challengeCompletionTimings, challengeCompletionAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(challengeCompletionTimings, challengeCompletionAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(challengeCompletionTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 挑战完成：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const challengeCompletionSeq = [
  [0, 'medium'], [200, 'medium'], [400, 'heavy'], [600, 'heavy'], [900, 'medium'], [980, 'medium'],
  [1060, 'light'], [1140, 'light']
]

function playChallengeCompletion() {
  challengeCompletionSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
