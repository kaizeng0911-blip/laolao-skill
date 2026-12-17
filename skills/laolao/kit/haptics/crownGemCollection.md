# 震动：收集宝石皇冠（crownGemCollection）

- 感觉：7 段，带持续震动，一共 1 秒
- 适合：拿到宝石、皇冠
- iOS 写法来自 SwiftfulHaptics（MIT）· https://github.com/SwiftfulThinking/SwiftfulHaptics，调用是 `.crownGemCollection()`。
- 不想装库：用 `kit/haptics/crownGemCollection.ahap`（苹果的震动格式）配 CHHapticEngine 播放，效果一样。

## iOS（SwiftUI）

```swift
// 1. Xcode → File → Add Package Dependencies，粘贴：
//    https://github.com/SwiftfulThinking/SwiftfulHaptics.git
// 2. 在要用的文件里：
import SwiftfulHaptics

let haptics = HapticManager()

// 页面出现时先准备，第一次震不会慢半拍
haptics.prepareHaptic(option: .crownGemCollection())

// 需要的时候：
haptics.playHaptic(option: .crownGemCollection())

// 页面消失时释放
haptics.tearDownHaptic(option: .crownGemCollection())
```

## 安卓（Jetpack Compose）

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 收集宝石皇冠：每段多少毫秒、多强（0 = 停，255 = 最强），照着 iOS 的波形换算 */
private val crownGemCollectionTimings = longArrayOf(25, 75, 25, 55, 20, 60, 25, 50, 30, 55, 25, 155, 405)
private val crownGemCollectionAmps = intArrayOf(153, 0, 136, 0, 119, 0, 102, 0, 102, 0, 85, 0, 102)

fun playCrownGemCollection(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31)
        context.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= 26) {
        val effect = if (vibrator.hasAmplitudeControl())
            VibrationEffect.createWaveform(crownGemCollectionTimings, crownGemCollectionAmps, -1)
        else  // 不支持强弱的手机：只按开 / 停震
            VibrationEffect.createWaveform(crownGemCollectionTimings, crownGemCollectionAmps.map { if (it > 0) 255 else 0 }.toIntArray(), -1)
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION") vibrator.vibrate(crownGemCollectionTimings.sum())
    }
}

// AndroidManifest.xml 里要加：<uses-permission android:name="android.permission.VIBRATE" />
```

## 微信小程序

```js
// 收集宝石皇冠：小程序只有短震（light / medium / heavy），按时间排一串来模仿 iOS 的波形
// [第几毫秒, 强度]
const crownGemCollectionSeq = [
  [0, 'medium'], [100, 'medium'], [180, 'medium'], [260, 'light'], [339, 'light'], [420, 'light'],
  [600, 'light'], [679, 'light'], [759, 'light'], [839, 'light'], [919, 'light']
]

function playCrownGemCollection() {
  crownGemCollectionSeq.forEach(([t, type]) => setTimeout(() => wx.vibrateShort({ type }), t))
}
```
