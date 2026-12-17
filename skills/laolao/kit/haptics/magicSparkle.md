# 震动：魔法闪光（magicSparkle）

- 感觉：8 下，一共 1.18 秒
- 适合：亮晶晶、施魔法
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.magicSparkle()`。
- 不想装库：用 `kit/haptics/magicSparkle.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .magicSparkle())

// 需要的时候：
haptics.playHaptic(option: .magicSparkle())

// 页面消失时释放
haptics.tearDownHaptic(option: .magicSparkle())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 魔法闪光：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val magicSparkleTimings = longArrayOf(10, 25, 160, 25, 80, 25, 175, 25, 110, 25, 175, 25, 165, 25, 105, 25)
private val magicSparkleAmps = intArrayOf(0, 153, 0, 119, 0, 68, 0, 119, 0, 85, 0, 85, 0, 85, 0, 85)

fun playMagicSparkle(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(magicSparkleTimings, magicSparkleAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(magicSparkleTimings, magicSparkleAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(magicSparkleTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 魔法闪光：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const magicSparkleSeq = [
  [14, 'medium'], [197, 'medium'], [302, 'light'], [500, 'medium'], [637, 'light'], [837, 'light'],
  [1026, 'light'], [1157, 'light']
]

function playMagicSparkle() {
  magicSparkleSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
