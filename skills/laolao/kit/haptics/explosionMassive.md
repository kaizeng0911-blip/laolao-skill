# 震动：大爆炸（explosionMassive）

- 感觉：4 段，带持续震动，一共 1.8 秒
- 适合：大爆炸、Boss 倒下
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.explosionMassive()`。
- 不想装库：用 `kit/haptics/explosionMassive.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .explosionMassive())

// 需要的时候：
haptics.playHaptic(option: .explosionMassive())

// 页面消失时释放
haptics.tearDownHaptic(option: .explosionMassive())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 大爆炸：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val explosionMassiveTimings = longArrayOf(25, 25, 150, 190, 115, 35, 25, 25, 180, 185, 305, 295, 240)
private val explosionMassiveAmps = intArrayOf(153, 0, 17, 51, 85, 0, 255, 0, 170, 136, 102, 68, 34)

fun playExplosionMassive(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(explosionMassiveTimings, explosionMassiveAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(explosionMassiveTimings, explosionMassiveAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(explosionMassiveTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 大爆炸：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const explosionMassiveSeq = [
  [0, 'medium'], [50, 'light'], [130, 'light'], [210, 'light'], [290, 'light'], [370, 'light'],
  [450, 'light'], [540, 'heavy'], [590, 'medium'], [670, 'medium'], [750, 'medium'], [830, 'medium'],
  [909, 'medium'], [989, 'light'], [1069, 'light'], [1150, 'light'], [1230, 'light'], [1310, 'light'],
  [1390, 'light'], [1470, 'light'], [1550, 'light'], [1630, 'light']
]

function playExplosionMassive() {
  explosionMassiveSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
