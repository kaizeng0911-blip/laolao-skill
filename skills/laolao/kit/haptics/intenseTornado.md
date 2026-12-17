# 震动：强烈龙卷（intenseTornado）

- 感觉：13 段，带持续震动，一共 2 秒
- 适合：剧烈旋转
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.intenseTornado()`。
- 不想装库：用 `kit/haptics/intenseTornado.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .intenseTornado())

// 需要的时候：
haptics.playHaptic(option: .intenseTornado())

// 页面消失时释放
haptics.tearDownHaptic(option: .intenseTornado())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 强烈龙卷：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val intenseTornadoTimings = longArrayOf(525, 80, 85, 50, 55, 60, 85, 130, 120, 120, 40, 25, 105, 20, 5, 500)
private val intenseTornadoAmps = intArrayOf(85, 119, 153, 187, 153, 119, 153, 187, 153, 187, 153, 187, 153, 119, 170, 204)

fun playIntenseTornado(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(intenseTornadoTimings, intenseTornadoAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(intenseTornadoTimings, intenseTornadoAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(intenseTornadoTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 强烈龙卷：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const intenseTornadoSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'light'], [580, 'medium'], [659, 'medium'], [739, 'medium'], [819, 'medium'], [899, 'medium'],
  [979, 'heavy'], [1049, 'medium'], [1140, 'medium'], [1200, 'medium'], [1300, 'medium'], [1350, 'medium'],
  [1460, 'medium'], [1500, 'medium'], [1540, 'heavy'], [1620, 'heavy'], [1700, 'heavy'], [1780, 'heavy'],
  [1860, 'heavy'], [1940, 'heavy']
]

function playIntenseTornado() {
  intenseTornadoSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
