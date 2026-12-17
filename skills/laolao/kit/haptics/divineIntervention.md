# 震动：神降（divineIntervention）

- 感觉：9 段，带持续震动，一共 2.5 秒
- 适合：神圣力量降临
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.divineIntervention()`。
- 不想装库：用 `kit/haptics/divineIntervention.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .divineIntervention())

// 需要的时候：
haptics.playHaptic(option: .divineIntervention())

// 页面消失时释放
haptics.tearDownHaptic(option: .divineIntervention())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 神降：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val divineInterventionTimings = longArrayOf(380, 225, 95, 25, 75, 95, 110, 800, 95, 25, 580)
private val divineInterventionAmps = intArrayOf(34, 68, 0, 221, 0, 170, 136, 204, 102, 153, 102)

fun playDivineIntervention(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(divineInterventionTimings, divineInterventionAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(divineInterventionTimings, divineInterventionAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(divineInterventionTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 神降：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const divineInterventionSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'light'], [560, 'light'], [700, 'heavy'], [800, 'medium'], [880, 'medium'], [960, 'medium'],
  [1040, 'heavy'], [1120, 'heavy'], [1200, 'heavy'], [1280, 'heavy'], [1360, 'heavy'], [1400, 'medium'],
  [1440, 'heavy'], [1520, 'heavy'], [1600, 'heavy'], [1650, 'heavy'], [1760, 'heavy'], [1800, 'light'],
  [1880, 'medium'], [1960, 'light'], [2040, 'light'], [2120, 'light'], [2200, 'light'], [2280, 'light'],
  [2360, 'light'], [2440, 'light']
]

function playDivineIntervention() {
  divineInterventionSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
