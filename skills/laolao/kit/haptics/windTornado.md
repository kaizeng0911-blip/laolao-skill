# 震动：龙卷风（windTornado）

- 感觉：9 段，带持续震动，一共 1.82 秒
- 适合：风系技能
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.windTornado()`。
- 不想装库：用 `kit/haptics/windTornado.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .windTornado())

// 需要的时候：
haptics.playHaptic(option: .windTornado())

// 页面消失时释放
haptics.tearDownHaptic(option: .windTornado())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 龙卷风：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val windTornadoTimings = longArrayOf(260, 240, 100, 50, 245, 110, 800, 20)
private val windTornadoAmps = intArrayOf(17, 51, 170, 204, 170, 136, 204, 119)

fun playWindTornado(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(windTornadoTimings, windTornadoAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(windTornadoTimings, windTornadoAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(windTornadoTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 龙卷风：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const windTornadoSeq = [
  [0, 'light'], [80, 'light'], [160, 'light'], [240, 'light'], [320, 'light'], [400, 'light'],
  [480, 'medium'], [580, 'heavy'], [659, 'medium'], [739, 'medium'], [800, 'medium'], [899, 'medium'],
  [979, 'medium'], [1059, 'heavy'], [1140, 'heavy'], [1200, 'heavy'], [1300, 'heavy'], [1380, 'heavy'],
  [1460, 'heavy'], [1540, 'heavy'], [1600, 'heavy'], [1700, 'heavy'], [1780, 'heavy']
]

function playWindTornado() {
  windTornadoSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
