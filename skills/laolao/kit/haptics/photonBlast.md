# 震动：光子炮（photonBlast）

- 感觉：11 段，带持续震动，一共 930 毫秒
- 适合：光束轰击
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.photonBlast()`。
- 不想装库：用 `kit/haptics/photonBlast.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .photonBlast())

// 需要的时候：
haptics.playHaptic(option: .photonBlast())

// 页面消失时释放
haptics.tearDownHaptic(option: .photonBlast())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 光子炮：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val photonBlastTimings = longArrayOf(300, 25, 25, 25, 55, 25, 55, 25, 50, 30, 50, 30, 55, 25, 55, 25, 55, 25)
private val photonBlastAmps = intArrayOf(136, 255, 0, 204, 0, 204, 0, 204, 0, 204, 0, 204, 0, 204, 0, 204, 0, 204)

fun playPhotonBlast(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(photonBlastTimings, photonBlastAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(photonBlastTimings, photonBlastAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(photonBlastTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 光子炮：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const photonBlastSeq = [
  [0, 'medium'], [80, 'medium'], [160, 'medium'], [240, 'medium'], [300, 'heavy'], [350, 'heavy'],
  [430, 'heavy'], [510, 'heavy'], [590, 'heavy'], [669, 'heavy'], [750, 'heavy'], [830, 'heavy'],
  [910, 'heavy']
]

function playPhotonBlast() {
  photonBlastSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
