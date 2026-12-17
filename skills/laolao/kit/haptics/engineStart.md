# 震动：引擎发动（engineStart）

- 感觉：4 段，带持续震动，一共 2 秒
- 适合：发动机启动、准备出发
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.engineStart()`。
- 不想装库：用 `kit/haptics/engineStart.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .engineStart())

// 需要的时候：
haptics.playHaptic(option: .engineStart())

// 页面消失时释放
haptics.tearDownHaptic(option: .engineStart())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 引擎发动：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val engineStartTimings = longArrayOf(25, 75, 185, 345, 75, 95, 25, 25, 160, 995)
private val engineStartAmps = intArrayOf(102, 0, 68, 34, 68, 0, 204, 0, 136, 102)

fun playEngineStart(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(engineStartTimings, engineStartAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(engineStartTimings, engineStartAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(engineStartTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 引擎发动：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const engineStartSeq = [
  [0, 'light'], [100, 'light'], [180, 'light'], [260, 'light'], [340, 'light'], [420, 'light'],
  [500, 'light'], [580, 'light'], [659, 'light'], [800, 'heavy'], [850, 'medium'], [930, 'medium'],
  [1010, 'light'], [1090, 'light'], [1170, 'light'], [1250, 'light'], [1330, 'light'], [1410, 'light'],
  [1490, 'light'], [1570, 'light'], [1650, 'light'], [1730, 'light'], [1810, 'light'], [1890, 'light'],
  [1970, 'light']
]

function playEngineStart() {
  engineStartSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
