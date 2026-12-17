# 震动：狂暴（berserkerRage）

- 感觉：12 段，带持续震动，一共 2 秒
- 适合：进入狂暴状态
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.berserkerRage()`。
- 不想装库：用 `kit/haptics/berserkerRage.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .berserkerRage())

// 需要的时候：
haptics.playHaptic(option: .berserkerRage())

// 页面消失时释放
haptics.tearDownHaptic(option: .berserkerRage())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 狂暴：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val berserkerRageTimings = longArrayOf(25, 235, 25, 150, 25, 80, 15, 25, 220, 25, 70, 130, 75, 25, 70, 410, 95, 105, 200)
private val berserkerRageAmps = intArrayOf(102, 0, 136, 0, 170, 0, 187, 221, 0, 255, 187, 221, 187, 221, 170, 204, 0, 51, 85)

fun playBerserkerRage(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(berserkerRageTimings, berserkerRageAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(berserkerRageTimings, berserkerRageAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(berserkerRageTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 狂暴：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const berserkerRageSeq = [
  [0, 'light'], [260, 'medium'], [439, 'medium'], [540, 'heavy'], [800, 'heavy'], [880, 'heavy'],
  [960, 'heavy'], [1040, 'medium'], [1100, 'heavy'], [1200, 'heavy'], [1280, 'heavy'], [1360, 'heavy'],
  [1440, 'medium'], [1500, 'heavy'], [1700, 'light'], [1780, 'light'], [1860, 'light'], [1940, 'light']
]

function playBerserkerRage() {
  berserkerRageSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
