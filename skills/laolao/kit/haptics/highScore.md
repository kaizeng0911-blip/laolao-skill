# 震动：新高分（highScore）

- 感觉：7 段，带持续震动，一共 1.5 秒
- 适合：打破最高分
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.highScore()`。
- 不想装库：用 `kit/haptics/highScore.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .highScore())

// 需要的时候：
haptics.playHaptic(option: .highScore())

// 页面消失时释放
haptics.tearDownHaptic(option: .highScore())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 新高分：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val highScoreTimings = longArrayOf(25, 75, 25, 95, 25, 90, 30, 90, 30, 90, 30, 145, 755)
private val highScoreAmps = intArrayOf(255, 0, 204, 0, 170, 0, 153, 0, 136, 0, 102, 0, 136)

fun playHighScore(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(highScoreTimings, highScoreAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(highScoreTimings, highScoreAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(highScoreTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 新高分：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const highScoreSeq = [
  [0, 'heavy'], [100, 'heavy'], [220, 'medium'], [339, 'medium'], [459, 'medium'], [580, 'light'],
  [750, 'medium'], [830, 'medium'], [909, 'medium'], [989, 'medium'], [1069, 'medium'], [1150, 'medium'],
  [1230, 'medium'], [1310, 'medium'], [1390, 'medium'], [1470, 'medium']
]

function playHighScore() {
  highScoreSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
