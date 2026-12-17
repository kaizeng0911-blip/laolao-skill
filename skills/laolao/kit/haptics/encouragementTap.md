# 震动：鼓励一下（encouragementTap）

- 感觉：3 下，一共 320 毫秒
- 适合：给用户一个小鼓励
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.encouragementTap()`。
- 不想装库：用 `kit/haptics/encouragementTap.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .encouragementTap())

// 需要的时候：
haptics.playHaptic(option: .encouragementTap())

// 页面消失时释放
haptics.tearDownHaptic(option: .encouragementTap())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 鼓励一下：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val encouragementTapTimings = longArrayOf(25, 125, 20, 130, 25)
private val encouragementTapAmps = intArrayOf(136, 0, 136, 0, 85)

fun playEncouragementTap(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(encouragementTapTimings, encouragementTapAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(encouragementTapTimings, encouragementTapAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(encouragementTapTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 鼓励一下：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const encouragementTapSeq = [
  [0, 'medium'], [150, 'medium'], [300, 'light']
]

function playEncouragementTap() {
  encouragementTapSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
