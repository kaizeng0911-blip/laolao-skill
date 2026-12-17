# 震动：激光炮（laserCannon）

- 感觉：5 段，带持续震动，一共 1.2 秒
- 适合：大口径激光
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.laserCannon()`。
- 不想装库：用 `kit/haptics/laserCannon.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .laserCannon())

// 需要的时候：
haptics.playHaptic(option: .laserCannon())

// 页面消失时释放
haptics.tearDownHaptic(option: .laserCannon())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 激光炮：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val laserCannonTimings = longArrayOf(600, 25, 580)
private val laserCannonAmps = intArrayOf(136, 255, 204)

fun playLaserCannon(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(laserCannonTimings, laserCannonAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(laserCannonTimings, laserCannonAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(laserCannonTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 激光炮：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const laserCannonSeq = [
  [0, 'medium'], [80, 'medium'], [160, 'medium'], [240, 'medium'], [320, 'medium'], [400, 'medium'],
  [480, 'medium'], [560, 'medium'], [600, 'heavy'], [679, 'heavy'], [759, 'heavy'], [839, 'heavy'],
  [919, 'heavy'], [999, 'heavy'], [1079, 'heavy'], [1160, 'heavy']
]

function playLaserCannon() {
  laserCannonSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
